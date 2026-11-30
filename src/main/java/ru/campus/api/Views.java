package ru.campus.api;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import ru.campus.domain.*;

public final class Views {
    private Views() {}

    public record Ref(long id, String name) {}
    public record Person(long id, String name, String email, Role role) {
        public static Person of(User u) { return new Person(u.getId(), u.getName(), u.getEmail(), u.getRole()); }
    }
    public record CourseItem(long id, String title, String description, Ref teacher, Ref category) {
        public static CourseItem of(Course c) {
            return new CourseItem(c.getId(), c.getTitle(), c.getDescription(),
                    new Ref(c.getTeacher().getId(), c.getTeacher().getName()),
                    new Ref(c.getCategory().getId(), c.getCategory().getName()));
        }
    }
    public record CoursePage(CourseItem course, List<Ref> tags, List<ModuleItem> modules, List<Ref> quizzes) {}
    public record ModuleItem(long id, String title, int position, List<LessonItem> lessons) {
        public static ModuleItem of(CourseModule m) {
            return new ModuleItem(m.getId(), m.getTitle(), m.getPosition(),
                    m.getLessons().stream().sorted(Comparator.comparingInt(Lesson::getPosition))
                            .map(LessonItem::of).toList());
        }
    }
    public record LessonItem(long id, String title, String content, int position, Instant scheduledAt, List<TaskItem> assignments) {
        public static LessonItem of(Lesson l) {
            return new LessonItem(l.getId(), l.getTitle(), l.getContent(), l.getPosition(), l.getScheduledAt(),
                    l.getAssignments().stream().map(TaskItem::of).toList());
        }
    }
    public record TaskItem(long id, String title, String description, Instant dueAt, int maxScore) {
        public static TaskItem of(Assignment a) {
            return new TaskItem(a.getId(), a.getTitle(), a.getDescription(), a.getDueAt(), a.getMaxScore());
        }
    }
    public record WorkItem(long id, long assignmentId, String title, long studentId, String content,
                           Instant submittedAt, Integer score, int maxScore, String feedback) {
        public static WorkItem of(Submission s) {
            Assignment a = s.getAssignment();
            return new WorkItem(s.getId(), a.getId(), a.getTitle(), s.getStudent().getId(), s.getContent(),
                    s.getSubmittedAt(), s.getScore(), a.getMaxScore(), s.getFeedback());
        }
    }
    public record QuestionItem(long id, String text, List<Ref> options) {}
    public record QuizPage(long id, String title, List<QuestionItem> questions) {}
    public record Result(long id, long quizId, String title, long studentId, int score, int total, Instant takenAt) {
        public static Result of(QuizSubmission s) {
            return new Result(s.getId(), s.getQuiz().getId(), s.getQuiz().getTitle(),
                    s.getStudent().getId(), s.getScore(), s.getTotal(), s.getTakenAt());
        }
    }
    public record Review(long id, String student, int rating, String comment) {
        public static Review of(CourseReview r) {
            return new Review(r.getId(), r.getStudent().getName(), r.getRating(), r.getComment());
        }
    }
}
