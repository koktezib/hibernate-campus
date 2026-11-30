package ru.campus.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.domain.*;
import ru.campus.repository.*;
import java.util.*;

@Service
@Transactional
public class Access {
    private final CourseRepository courses;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;

    public Access(CourseRepository courses,
            UserRepository users,
            EnrollmentRepository enrollments) {
        this.courses = courses;
        this.users = users;
        this.enrollments = enrollments;
    }

    public static <T> T require(Optional<T> value, String label) {
        return value.orElseThrow(() -> new DomainError(DomainError.Kind.MISSING, label + " не найден(а)"));
    }

    public Course lockCourse(long id) {
        return require(courses.lockById(id), "Курс");
    }

    public User user(long id, Role role) {
        User user = require(users.findById(id), "Пользователь");
        if (user.getRole() != role) {
            throw new DomainError(DomainError.Kind.FORBIDDEN, "Требуется роль " + role);
        }
        return user;
    }

    public void teacher(Course course, long teacherId) {
        if (course.getTeacher().getId() != teacherId) {
            throw new DomainError(DomainError.Kind.FORBIDDEN, "Операция доступна преподавателю курса");
        }
    }

    public User participant(Course course, long studentId) {
        lockCourse(course.getId());
        User student = user(studentId, Role.STUDENT);
        boolean active = enrollments.findByCourseIdAndStudentId(course.getId(), studentId)
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE).isPresent();
        if (!active) {
            throw new DomainError(DomainError.Kind.FORBIDDEN, "Сначала запишитесь на курс");
        }
        return student;
    }
}
