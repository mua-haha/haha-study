package com.exameditor.repository;

import com.exameditor.model.Answer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AnswerRepository extends JpaRepository<Answer, Long> {
    List<Answer> findBySubmissionId(Long submissionId);

    @Query("SELECT a FROM Answer a JOIN FETCH a.question q WHERE a.submission.exam.id = :examId")
    List<Answer> findBySubmissionExamId(@Param("examId") Long examId);
}
