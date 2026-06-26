package com.exameditor.repository;

import com.exameditor.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByExamIdOrderBySortOrderAsc(Long examId);
    void deleteByExamId(Long examId);
    List<Question> findByExamIsNullAndTenantIdOrderByCreatedAtDesc(Long tenantId);
    List<Question> findByExamIsNullAndCreatorIdOrderByCreatedAtDesc(Long creatorId);
    List<Question> findByExamIsNullAndType(String type);
    List<Question> findByExamIsNullAndCategory(String category);
    List<Question> findByExamIsNull();
    List<Question> findAllByExamIsNullOrderByCreatedAtDesc();
    List<Question> findByTenantIdAndExamIsNullOrderByCreatedAtDesc(Long tenantId);
    List<Question> findByCreatorIdAndExamIsNullOrderByCreatedAtDesc(Long creatorId);
}
