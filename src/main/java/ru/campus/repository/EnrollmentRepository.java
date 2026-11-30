package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.Enrollment;
import ru.campus.domain.EnrollmentStatus;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    Optional<Enrollment> findByCourseIdAndStudentId(long courseId, long studentId);
    boolean existsByCourseId(long courseId);
    List<Enrollment> findByCourseIdAndStatusOrderById(long courseId, EnrollmentStatus status);
    List<Enrollment> findByStudentIdAndStatusOrderById(long studentId, EnrollmentStatus status);
}
