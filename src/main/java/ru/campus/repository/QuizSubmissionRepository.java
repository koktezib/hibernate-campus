package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.QuizSubmission;
import java.util.List;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {
    List<QuizSubmission> findByQuizIdOrderById(long quizId);
    List<QuizSubmission> findByStudentIdOrderById(long studentId);
}
