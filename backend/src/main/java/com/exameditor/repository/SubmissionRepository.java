package com.exameditor.repository;

import com.exameditor.model.Submission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByExamId(Long examId);
    long countByExamId(Long examId);
    Page<Submission> findByExamIdOrderBySubmittedAtDesc(Long examId, Pageable pageable);

    @Query("SELECT s FROM Submission s JOIN FETCH s.answers a JOIN FETCH a.question q WHERE s.exam.id = :examId")
    List<Submission> findWithAnswersByExamId(@Param("examId") Long examId);

    @Query("SELECT s.exam.id, COUNT(s) FROM Submission s WHERE s.exam.id IN :examIds GROUP BY s.exam.id")
    List<Object[]> countByExamIds(@Param("examIds") List<Long> examIds);
}
