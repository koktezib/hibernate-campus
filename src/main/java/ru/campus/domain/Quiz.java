package ru.campus.domain;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "quizzes")
public class Quiz extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false, unique = true)
    private CourseModule module;

    @Column(nullable = false)
    private String title;

    @OneToMany(mappedBy = "quiz", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Question> questions = new ArrayList<>();

    protected Quiz() {}

    public Quiz(CourseModule module, String title) {
        this.module = module;
        this.title = title;
    }

    public Question addQuestion(String text) {
        Question question = new Question(this, text);
        questions.add(question);
        return question;
    }

    public CourseModule getModule() {
        return module;
    }

    public String getTitle() {
        return title;
    }

    public List<Question> getQuestions() {
        return questions;
    }
}
