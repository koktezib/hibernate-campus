package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.Quiz;
import java.util.List;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByModuleCourseIdOrderById(long courseId);
    boolean existsByModuleId(long moduleId);
}
