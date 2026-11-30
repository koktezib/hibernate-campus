package ru.campus.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import ru.campus.domain.Role;

public final class Requests {
    private Requests() {}

    public record NewUser(@NotBlank @Size(max=255) String name, @NotBlank @Email @Size(max=255) String email,
                          @NotNull Role role) {}
    public record Name(@NotBlank @Size(max=255) String name) {}
    public record CourseForm(@NotBlank @Size(max=255) String title, @NotBlank String description,
                             @Positive long teacherId, @Positive long categoryId,
                             @NotNull Set<@NotNull @Positive Long> tagIds) {}
    public record ModuleForm(@NotBlank @Size(max=255) String title, @Positive int position) {}
    public record LessonForm(@NotBlank @Size(max=255) String title, @NotBlank String content,
                             @Positive int position, @NotNull Instant scheduledAt) {}
    public record Task(@Positive long teacherId, @NotBlank @Size(max=255) String title, @NotBlank String description,
                       @NotNull @Future Instant dueAt, @Positive int maxScore) {}
    public record Work(@Positive long studentId, @NotBlank String content) {}
    public record Grade(@Positive long teacherId, @NotNull @PositiveOrZero Integer score, @NotNull String feedback) {}
    public record QuizForm(@Positive long teacherId, @NotBlank @Size(max=255) String title,
                           @NotEmpty List<@NotNull @Valid QuestionForm> questions) {}
    public record QuestionForm(@NotBlank String text, @NotNull @Size(min=2) List<@NotNull @Valid Option> options) {}
    public record Option(@NotBlank String text, @NotNull Boolean correct) {}
    public record Attempt(@Positive long studentId, @NotEmpty Map<@Positive Long, @NotNull @Positive Long> answers) {}
    public record ReviewForm(@Positive long studentId, @Min(1) @Max(5) int rating, @NotBlank String comment) {}
}
