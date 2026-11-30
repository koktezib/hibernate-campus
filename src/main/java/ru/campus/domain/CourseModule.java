package ru.campus.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "course_modules", uniqueConstraints = @UniqueConstraint(columnNames = {"course_id", "position"}))
public class CourseModule extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private int position;

    @OneToMany(mappedBy = "module", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<Lesson> lessons = new ArrayList<>();

    protected CourseModule() {}

    public CourseModule(Course course, String title, int position) {
        this.course = course;
        this.title = title;
        this.position = position;
    }

    public Lesson addLesson(String title, String content, int position, Instant scheduledAt) {
        Lesson lesson = new Lesson(this, title, content, position, scheduledAt);
        lessons.add(lesson);
        return lesson;
    }

    public Course getCourse() {
        return course;
    }

    public String getTitle() {
        return title;
    }

    public int getPosition() {
        return position;
    }

    public List<Lesson> getLessons() {
        return lessons;
    }
}
