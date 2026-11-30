package ru.campus.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "lessons", uniqueConstraints = @UniqueConstraint(columnNames = {"module_id", "position"}))
public class Lesson extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private CourseModule module;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private Instant scheduledAt;

    @OneToMany(mappedBy = "lesson", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Assignment> assignments = new ArrayList<>();

    protected Lesson() {}

    public Lesson(CourseModule module, String title, String content, int position, Instant scheduledAt) {
        this.module = module;
        this.title = title;
        this.content = content;
        this.position = position;
        this.scheduledAt = scheduledAt;
    }

    public Assignment addAssignment(String title, String description, Instant dueAt, int maxScore) {
        Assignment assignment = new Assignment(this, title, description, dueAt, maxScore);
        assignments.add(assignment);
        return assignment;
    }

    public CourseModule getModule() {
        return module;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public int getPosition() {
        return position;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public List<Assignment> getAssignments() {
        return assignments;
    }
}
