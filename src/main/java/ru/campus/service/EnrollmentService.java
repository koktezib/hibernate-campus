package ru.campus.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.domain.*;
import ru.campus.repository.*;
import java.util.*;
import java.time.Instant;

@Service
@Transactional
public class EnrollmentService {
    private final Access access;
    private final EnrollmentRepository entries;
    private final CourseReviewRepository reviews;
    private final CourseRepository courses;

    public EnrollmentService(Access access,
            EnrollmentRepository entries,
            CourseReviewRepository reviews,
            CourseRepository courses) {
        this.access = access;
        this.entries = entries;
        this.reviews = reviews;
        this.courses = courses;
    }

    public void enroll(long courseId, long studentId) {
        Course course = access.lockCourse(courseId);
        User student = access.user(studentId, Role.STUDENT);
        Optional<Enrollment> existing = entries.findByCourseIdAndStudentId(courseId, studentId);
        if (existing.isEmpty()) {
            entries.save(new Enrollment(student, course, Instant.now(), EnrollmentStatus.ACTIVE));
            return;
        }
        if (existing.get().getStatus() == EnrollmentStatus.ACTIVE) {
            throw new DomainError(DomainError.Kind.CONFLICT, "Студент уже записан на курс");
        }
        existing.get().reactivate(Instant.now());
    }

    public void withdraw(long courseId, long studentId) {
        access.lockCourse(courseId);
        Access.require(entries.findByCourseIdAndStudentId(courseId, studentId), "Запись").withdraw();
    }

    @Transactional(readOnly = true)
    public List<Person> students(long courseId) {
        Access.require(courses.findById(courseId), "Курс");
        return entries.findByCourseIdAndStatusOrderById(courseId, EnrollmentStatus.ACTIVE)
                .stream().map(e -> Person.of(e.getStudent())).toList();
    }

    @Transactional(readOnly = true)
    public List<CourseItem> courses(long studentId) {
        access.user(studentId, Role.STUDENT);
        return entries.findByStudentIdAndStatusOrderById(studentId, EnrollmentStatus.ACTIVE)
                .stream().map(e -> CourseItem.of(e.getCourse())).toList();
    }

    public Review review(long courseId, ReviewForm form) {
        Course course = access.lockCourse(courseId);
        User student = access.participant(course, form.studentId());
        return Review.of(reviews.save(new CourseReview(course, student, form.rating(), form.comment(), Instant.now())));
    }

    @Transactional(readOnly = true)
    public List<Review> reviews(long courseId) {
        Access.require(courses.findById(courseId), "Курс");
        return reviews.findByCourseIdOrderById(courseId).stream().map(Review::of).toList();
    }
}
