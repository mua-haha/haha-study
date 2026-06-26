package com.exameditor.service;

import com.exameditor.dto.QuestionDTO;
import com.exameditor.dto.OptionDTO;
import com.exameditor.model.*;
import com.exameditor.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@Service
public class QuestionBankService {

    private final QuestionRepository questionRepository;

    public QuestionBankService(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    public Page<Question> list(String role, Long userId, Long tenantId, int page, int size, String search, String category) {
        var pageable = PageRequest.of(page, size);

        List<Question> all;
        if ("SUPER_ADMIN".equals(role)) {
            all = questionRepository.findAllByExamIsNullOrderByCreatedAtDesc();
        } else if ("TENANT_ADMIN".equals(role) && tenantId != null) {
            all = questionRepository.findByTenantIdAndExamIsNullOrderByCreatedAtDesc(tenantId);
        } else {
            all = questionRepository.findByCreatorIdAndExamIsNullOrderByCreatedAtDesc(userId);
        }

        if (search != null && !search.isEmpty()) {
            all = all.stream().filter(q -> q.getTitle().contains(search)).toList();
        }
        if (category != null && !category.isEmpty()) {
            all = all.stream().filter(q -> category.equals(q.getCategory())).toList();
        }

        int start = page * size;
        int end = Math.min(start + size, all.size());
        List<Question> pageContent = start < all.size() ? all.subList(start, end) : List.of();

        return new PageImpl<>(pageContent, pageable, all.size());
    }

    public Question findById(Long id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("题目不存在"));
    }

    public boolean canAccess(Question q, String role, Long userId, Long tenantId) {
        if ("SUPER_ADMIN".equals(role)) return true;
        if ("TENANT_ADMIN".equals(role) && tenantId != null && q.getTenant() != null
                && tenantId.equals(q.getTenant().getId())) return true;
        return q.getCreator() != null && q.getCreator().getId().equals(userId);
    }

    @Transactional
    public Question create(QuestionDTO dto, User creator) {
        var q = new Question();
        q.setCreator(creator);
        q.setTenant(creator.getTenant());
        q.setType(dto.getType());
        q.setTitle(dto.getTitle() != null ? dto.getTitle() : "");
        q.setTitleImage(dto.getTitleImage());
        q.setRequired(dto.getRequired() != null ? dto.getRequired() : false);
        q.setScore(dto.getScore() != null ? dto.getScore() : 0);
        q.setMaxSelect(dto.getMaxSelect());
        q.setCorrectAnswer(dto.getCorrectAnswer());
        q.setMaxLength(dto.getMaxLength());
        q.setCategory(dto.getCategory());

        if (dto.getOptions() != null) {
            for (int i = 0; i < dto.getOptions().size(); i++) {
                var oDTO = dto.getOptions().get(i);
                var opt = new Option();
                opt.setQuestion(q);
                opt.setSortOrder(i);
                opt.setLabel(oDTO.getLabel());
                opt.setText(oDTO.getText() != null ? oDTO.getText() : "");
                opt.setImage(oDTO.getImage());
                q.getOptions().add(opt);
            }
        }

        return questionRepository.save(q);
    }

    @Transactional
    public Question update(Long id, QuestionDTO dto) {
        var q = questionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("题目不存在"));

        q.setType(dto.getType());
        q.setTitle(dto.getTitle() != null ? dto.getTitle() : "");
        q.setTitleImage(dto.getTitleImage());
        q.setRequired(dto.getRequired() != null ? dto.getRequired() : false);
        q.setScore(dto.getScore() != null ? dto.getScore() : 0);
        q.setMaxSelect(dto.getMaxSelect());
        q.setCorrectAnswer(dto.getCorrectAnswer());
        q.setMaxLength(dto.getMaxLength());
        q.setCategory(dto.getCategory());

        q.getOptions().clear();
        if (dto.getOptions() != null) {
            for (int i = 0; i < dto.getOptions().size(); i++) {
                var oDTO = dto.getOptions().get(i);
                var opt = new Option();
                opt.setQuestion(q);
                opt.setSortOrder(i);
                opt.setLabel(oDTO.getLabel());
                opt.setText(oDTO.getText() != null ? oDTO.getText() : "");
                opt.setImage(oDTO.getImage());
                q.getOptions().add(opt);
            }
        }

        return questionRepository.save(q);
    }

    @Transactional
    public void delete(Long id) {
        questionRepository.deleteById(id);
    }

    public boolean canCopyToExam(Question source, String role, Long userId, Long tenantId) {
        if ("SUPER_ADMIN".equals(role)) return true;
        if ("TENANT_ADMIN".equals(role) && tenantId != null && source.getTenant() != null
                && tenantId.equals(source.getTenant().getId())) return true;
        return source.getCreator() != null && source.getCreator().getId().equals(userId);
    }

    public List<String> listCategories(String role, Long userId, Long tenantId) {
        List<Question> all;
        if ("SUPER_ADMIN".equals(role)) {
            all = questionRepository.findAllByExamIsNullOrderByCreatedAtDesc();
        } else if ("TENANT_ADMIN".equals(role) && tenantId != null) {
            all = questionRepository.findByTenantIdAndExamIsNullOrderByCreatedAtDesc(tenantId);
        } else {
            all = questionRepository.findByCreatorIdAndExamIsNullOrderByCreatedAtDesc(userId);
        }
        return all.stream()
                .map(Question::getCategory)
                .filter(c -> c != null && !c.isEmpty())
                .distinct()
                .sorted()
                .toList();
    }

    @Transactional
    public Question copyToExam(Long bankQuestionId, com.exameditor.model.Exam exam, int sortOrder, String role, Long userId, Long tenantId) {
        var source = questionRepository.findById(bankQuestionId)
                .orElseThrow(() -> new RuntimeException("题目不存在"));

        if (!canCopyToExam(source, role, userId, tenantId)) {
            throw new RuntimeException("无权限使用该题目");
        }

        var q = new Question();
        q.setExam(exam);
        q.setCreator(exam.getCreator());
        q.setTenant(exam.getTenant());
        q.setSortOrder(sortOrder);
        q.setType(source.getType());
        q.setTitle(source.getTitle());
        q.setTitleImage(source.getTitleImage());
        q.setRequired(source.getRequired());
        q.setScore(source.getScore());
        q.setMaxSelect(source.getMaxSelect());
        q.setCorrectAnswer(source.getCorrectAnswer());
        q.setMaxLength(source.getMaxLength());

        for (int i = 0; i < source.getOptions().size(); i++) {
            var srcOpt = source.getOptions().get(i);
            var opt = new Option();
            opt.setQuestion(q);
            opt.setSortOrder(i);
            opt.setLabel(srcOpt.getLabel());
            opt.setText(srcOpt.getText());
            opt.setImage(srcOpt.getImage());
            q.getOptions().add(opt);
        }

        return questionRepository.save(q);
    }

    public static QuestionDTO toDTO(Question q) {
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
        dto.setCategory(q.getCategory());
        dto.setCreatorId(q.getCreator() != null ? q.getCreator().getId() : null);
        dto.setCreatorName(q.getCreator() != null ? q.getCreator().getUsername() : null);
        dto.setOptions(q.getOptions().stream()
                .map(QuestionBankService::toOptionDTO)
                .toList());
        dto.setCreatedAt(q.getCreatedAt() != null ? q.getCreatedAt().toString() : null);
        return dto;
    }

    public static OptionDTO toOptionDTO(Option opt) {
        var dto = new OptionDTO();
        dto.setId(opt.getId());
        dto.setLabel(opt.getLabel());
        dto.setText(opt.getText());
        dto.setImage(opt.getImage());
        dto.setSortOrder(opt.getSortOrder());
        return dto;
    }
}
