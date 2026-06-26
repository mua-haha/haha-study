package com.exameditor.service;

import com.exameditor.dto.ExamDTO;
import com.exameditor.dto.OptionDTO;
import com.exameditor.dto.QuestionDTO;
import com.exameditor.model.*;
import com.exameditor.repository.ExamRepository;
import com.exameditor.repository.QuestionRepository;
import com.exameditor.repository.SubmissionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;
import java.util.Set;

@Service
public class ExamService {

    private static final Logger log = LoggerFactory.getLogger(ExamService.class);
    private static final Set<String> VALID_STATUSES = Set.of("draft", "published", "closed");
    private static final Set<String> VALID_VISIBILITIES = Set.of("PUBLIC", "TENANT", "PRIVATE");

    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final SubmissionRepository submissionRepository;
    private final MessageService messageService;

    public ExamService(ExamRepository examRepository, QuestionRepository questionRepository, SubmissionRepository submissionRepository, MessageService messageService) {
        this.examRepository = examRepository;
        this.questionRepository = questionRepository;
        this.submissionRepository = submissionRepository;
        this.messageService = messageService;
    }

    public Page<Exam> list(Long userId, String role, Long tenantId, String status, int page, int size) {
        var pageable = PageRequest.of(page, size);

        if ("SUPER_ADMIN".equals(role)) {
            if (status != null && !status.isEmpty()) {
                return examRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
            }
            return examRepository.findAll(pageable);
        }

        if ("TENANT_ADMIN".equals(role) && tenantId != null) {
            if (status != null && !status.isEmpty()) {
                return examRepository.findByTenantIdAndStatusOrderByCreatedAtDesc(tenantId, status, pageable);
            }
            return examRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        }

        // Regular USER or anonymous
        List<Exam> combined = new ArrayList<>();

        if (userId > 0) {
            if (status != null && !status.isEmpty()) {
                combined.addAll(examRepository.findByCreatorIdAndStatusOrderByCreatedAtDesc(userId, status, PageRequest.of(0, 1000)).getContent());
            } else {
                combined.addAll(examRepository.findByCreatorIdOrderByCreatedAtDesc(userId, pageable).getContent());
            }

            if (tenantId != null) {
                combined.addAll(examRepository.findTenantVisible(tenantId));
            }
        }

        combined.addAll(examRepository.findByStatusAndVisibilityOrderByCreatedAtDesc("published", "PUBLIC", pageable).getContent());

        var deduped = combined.stream().distinct().sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt())).toList();

        int start = page * size;
        int end = Math.min(start + size, deduped.size());
        List<Exam> pageContent = start < deduped.size() ? deduped.subList(start, end) : List.of();

        return new PageImpl<>(pageContent, pageable, deduped.size());
    }

    public Exam findById(Long id) {
        return examRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("问卷不存在"));
    }

    public boolean canAccess(Exam exam, Long userId, String role, Long tenantId) {
        if ("SUPER_ADMIN".equals(role)) return true;
        if ("TENANT_ADMIN".equals(role) && tenantId != null && tenantId.equals(exam.getTenant() != null ? exam.getTenant().getId() : null)) return true;
        return exam.getCreator().getId().equals(userId);
    }

    public boolean canView(Exam exam, Long userId, String role, Long tenantId) {
        if ("published".equals(exam.getStatus()) && "PUBLIC".equals(exam.getVisibility())) return true;
        if ("published".equals(exam.getStatus()) && "TENANT".equals(exam.getVisibility())) {
            if (exam.getCreator().getId().equals(userId)) return true;
            if (tenantId != null && exam.getTenant() != null && tenantId.equals(exam.getTenant().getId())) return true;
        }
        return canAccess(exam, userId, role, tenantId);
    }

    public boolean canCopy(Exam exam, Long userId, String role, Long tenantId) {
        if ("PUBLIC".equals(exam.getVisibility())) return true;
        return canAccess(exam, userId, role, tenantId);
    }

    public Map<Long, Long> batchSubmissionCount(List<Long> examIds) {
        if (examIds == null || examIds.isEmpty()) return Map.of();
        var counts = submissionRepository.countByExamIds(examIds);
        Map<Long, Long> map = new HashMap<>();
        for (var row : counts) {
            map.put((Long) row[0], (Long) row[1]);
        }
        return map;
    }

    @Transactional
    public Exam create(ExamDTO dto, User creator) {
        var exam = new Exam();
        exam.setCreator(creator);
        exam.setTenant(creator.getTenant());
        exam.setTitle(dto.getTitle());
        exam.setDescription(dto.getDescription());
        exam.setStatus("draft");
        exam.setVisibility(dto.getVisibility() != null && VALID_VISIBILITIES.contains(dto.getVisibility()) ? dto.getVisibility() : "PRIVATE");
        exam.setType(dto.getType() != null ? dto.getType() : "survey");
        if (dto.getDeadline() != null) {
            try {
                exam.setDeadline(LocalDateTime.parse(dto.getDeadline()));
            } catch (Exception e) {
                throw new RuntimeException("日期格式无效，请使用 yyyy-MM-ddTHH:mm:ss 格式");
            }
        }

        if (dto.getQuestions() != null) {
            for (int i = 0; i < dto.getQuestions().size(); i++) {
                var qDTO = dto.getQuestions().get(i);
                var question = toQuestionEntity(qDTO, exam, i);
                exam.getQuestions().add(question);
            }
        }

        var saved = examRepository.save(exam);
        saveToBankIfNeeded(dto.getQuestions(), saved.getQuestions(), exam);
        log.info("问卷创建: id={}, title={}", saved.getId(), saved.getTitle());
        return saved;
    }

    @Transactional
    public Exam update(Long id, ExamDTO dto) {
        var exam = examRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("问卷不存在"));

        exam.setTitle(dto.getTitle());
        exam.setDescription(dto.getDescription());
        if (dto.getVisibility() != null && VALID_VISIBILITIES.contains(dto.getVisibility())) {
            exam.setVisibility(dto.getVisibility());
        }
        if (dto.getDeadline() != null) {
            try {
                exam.setDeadline(LocalDateTime.parse(dto.getDeadline()));
            } catch (Exception e) {
                throw new RuntimeException("日期格式无效，请使用 yyyy-MM-ddTHH:mm:ss 格式");
            }
        }

        exam.getQuestions().clear();
        if (dto.getQuestions() != null) {
            for (int i = 0; i < dto.getQuestions().size(); i++) {
                var qDTO = dto.getQuestions().get(i);
                var question = toQuestionEntity(qDTO, exam, i);
                exam.getQuestions().add(question);
            }
        }

        var saved = examRepository.save(exam);
        saveToBankIfNeeded(dto.getQuestions(), saved.getQuestions(), exam);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        examRepository.deleteById(id);
    }

    @Transactional
    public Exam updateStatus(Long id, String status) {
        if (!VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("无效的状态值");
        }
        var exam = examRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("问卷不存在"));
        exam.setStatus(status);
        var saved = examRepository.save(exam);

        if ("published".equals(status)) {
            messageService.createMessage(
                    exam.getCreator(),
                    exam.getTenant(),
                    "success",
                    "问卷已发布",
                    "您创建的问卷「" + exam.getTitle() + "」已成功发布",
                    "exam",
                    exam.getId()
            );
        } else if ("closed".equals(status)) {
            messageService.createMessage(
                    exam.getCreator(),
                    exam.getTenant(),
                    "warning",
                    "问卷已关闭",
                    "您创建的问卷「" + exam.getTitle() + "」已关闭",
                    "exam",
                    exam.getId()
            );
        }

        return saved;
    }

    @Transactional
    public Exam copy(Long sourceId, User creator) {
        var source = examRepository.findById(sourceId)
                .orElseThrow(() -> new RuntimeException("问卷不存在"));
        var exam = new Exam();
        exam.setCreator(creator);
        exam.setTenant(creator.getTenant());
        exam.setTitle(source.getTitle() + " (副本)");
        exam.setDescription(source.getDescription());
        exam.setStatus("draft");
        exam.setVisibility(source.getVisibility());
        exam.setType(source.getType());
        if (source.getDeadline() != null) {
            exam.setDeadline(source.getDeadline());
        }

        for (int i = 0; i < source.getQuestions().size(); i++) {
            var srcQ = source.getQuestions().get(i);
            var q = new Question();
            q.setExam(exam);
            q.setCreator(creator);
            q.setTenant(creator.getTenant());
            q.setSortOrder(i);
            q.setType(srcQ.getType());
            q.setTitle(srcQ.getTitle());
            q.setTitleImage(srcQ.getTitleImage());
            q.setRequired(srcQ.getRequired());
            q.setScore(srcQ.getScore());
            q.setMaxSelect(srcQ.getMaxSelect());
            q.setCorrectAnswer(srcQ.getCorrectAnswer());
            q.setMaxLength(srcQ.getMaxLength());
            for (var srcOpt : srcQ.getOptions()) {
                var opt = new Option();
                opt.setQuestion(q);
                opt.setSortOrder(srcOpt.getSortOrder());
                opt.setLabel(srcOpt.getLabel());
                opt.setText(srcOpt.getText());
                opt.setImage(srcOpt.getImage());
                q.getOptions().add(opt);
            }
            exam.getQuestions().add(q);
        }

        log.info("问卷复制: sourceId={}, newId={}", sourceId, exam.getTitle());
        return examRepository.save(exam);
    }

    public static ExamDTO toDTO(Exam exam) {
        var dto = new ExamDTO();
        dto.setId(exam.getId());
        dto.setTitle(exam.getTitle());
        dto.setDescription(exam.getDescription());
        dto.setStatus(exam.getStatus());
        dto.setVisibility(exam.getVisibility());
        dto.setType(exam.getType());
        dto.setDeadline(exam.getDeadline() != null ? exam.getDeadline().toString() : null);
        dto.setCreatorId(exam.getCreator().getId());
        dto.setCreatorName(exam.getCreator().getNickname() != null ? exam.getCreator().getNickname() : exam.getCreator().getUsername());
        if (exam.getTenant() != null) {
            dto.setTenantId(exam.getTenant().getId());
            dto.setTenantName(exam.getTenant().getName());
        }
        dto.setCreatedAt(exam.getCreatedAt().toString());
        dto.setUpdatedAt(exam.getUpdatedAt().toString());
        dto.setQuestions(exam.getQuestions().stream()
                .map(ExamService::toQuestionDTO)
                .toList());
        return dto;
    }

    public static QuestionDTO toQuestionDTO(Question q) {
        var dto = new QuestionDTO();
        dto.setId(q.getId());
        dto.setType(q.getType());
        dto.setTitle(q.getTitle());
        dto.setTitleImage(q.getTitleImage());
        dto.setRequired(q.getRequired());
        dto.setScore(q.getScore());
        dto.setSortOrder(q.getSortOrder());
        dto.setMaxSelect(q.getMaxSelect());
        dto.setCorrectAnswer(q.getCorrectAnswer());
        dto.setMaxLength(q.getMaxLength());
        dto.setVisibleCondition(q.getVisibleCondition());
        dto.setOptions(q.getOptions().stream()
                .map(ExamService::toOptionDTO)
                .toList());
        return dto;
    }

    public static OptionDTO toOptionDTO(Option opt) {
        var dto = new OptionDTO();
        dto.setId(opt.getId());
        dto.setLabel(opt.getLabel());
        dto.setText(opt.getText());
        dto.setImage(opt.getImage());
        dto.setSortOrder(opt.getSortOrder());
        dto.setJumpTo(opt.getJumpTo());
        return dto;
    }

    private void saveToBankIfNeeded(List<QuestionDTO> dtos, List<Question> savedQuestions, Exam exam) {
        if (dtos == null) return;
        for (int i = 0; i < dtos.size() && i < savedQuestions.size(); i++) {
            if (Boolean.TRUE.equals(dtos.get(i).getSaveToBank())) {
                saveBankQuestion(savedQuestions.get(i), exam);
            }
        }
    }

    private void saveBankQuestion(Question source, Exam exam) {
        var bankQ = new Question();
        bankQ.setCreator(exam.getCreator());
        bankQ.setTenant(exam.getTenant());
        bankQ.setType(source.getType());
        bankQ.setTitle(source.getTitle());
        bankQ.setTitleImage(source.getTitleImage());
        bankQ.setRequired(source.getRequired());
        bankQ.setScore(source.getScore());
        bankQ.setMaxSelect(source.getMaxSelect());
        bankQ.setCorrectAnswer(source.getCorrectAnswer());
        bankQ.setMaxLength(source.getMaxLength());

        if (source.getOptions() != null) {
            for (var opt : source.getOptions()) {
                var newOpt = new Option();
                newOpt.setQuestion(bankQ);
                newOpt.setLabel(opt.getLabel());
                newOpt.setText(opt.getText());
                newOpt.setImage(opt.getImage());
                newOpt.setSortOrder(opt.getSortOrder());
                bankQ.getOptions().add(newOpt);
            }
        }

        questionRepository.save(bankQ);
    }

    private Question toQuestionEntity(QuestionDTO dto, Exam exam, int sortOrder) {
        var q = new Question();
        q.setExam(exam);
        q.setCreator(exam.getCreator());
        q.setTenant(exam.getTenant());
        q.setSortOrder(sortOrder);
        q.setType(dto.getType());
        q.setTitle(dto.getTitle() != null ? dto.getTitle() : "");
        q.setTitleImage(dto.getTitleImage());
        q.setRequired(dto.getRequired() != null ? dto.getRequired() : false);
        q.setScore(dto.getScore() != null ? dto.getScore() : 0);
        q.setMaxSelect(dto.getMaxSelect());
        q.setCorrectAnswer(dto.getCorrectAnswer());
        q.setMaxLength(dto.getMaxLength());
        q.setVisibleCondition(dto.getVisibleCondition());

        if (dto.getOptions() != null) {
            for (int i = 0; i < dto.getOptions().size(); i++) {
                var oDTO = dto.getOptions().get(i);
                var opt = new Option();
                opt.setQuestion(q);
                opt.setSortOrder(i);
                opt.setLabel(oDTO.getLabel());
                opt.setText(oDTO.getText() != null ? oDTO.getText() : "");
                opt.setImage(oDTO.getImage());
                opt.setJumpTo(oDTO.getJumpTo());
                q.getOptions().add(opt);
            }
        }

        return q;
    }
}
