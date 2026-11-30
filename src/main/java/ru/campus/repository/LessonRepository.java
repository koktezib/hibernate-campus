package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.Lesson;
import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findByModuleCourseIdOrderByScheduledAtAscIdAsc(long courseId);
}
