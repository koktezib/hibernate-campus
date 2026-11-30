package ru.campus.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "enrollments", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "course_id"}))
public class Enrollment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(nullable = false)
    private Instant enrolledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnrollmentStatus status;

    protected Enrollment() {}

    public Enrollment(User student, Course course, Instant enrolledAt, EnrollmentStatus status) {
        this.student = student;
        this.course = course;
        this.enrolledAt = enrolledAt;
        this.status = status;
    }

    public void withdraw() {
        status = EnrollmentStatus.WITHDRAWN;
    }

    public void reactivate(Instant now) {
        status = EnrollmentStatus.ACTIVE;
        enrolledAt = now;
    }

    public User getStudent() {
        return student;
    }

    public Course getCourse() {
        return course;
    }

    public Instant getEnrolledAt() {
        return enrolledAt;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }
}
