package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.CourseReview;
import java.util.List;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    List<CourseReview> findByCourseIdOrderById(long courseId);
}
