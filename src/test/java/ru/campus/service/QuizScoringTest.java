package ru.campus.service;

import java.util.*;
import org.junit.jupiter.api.Test;
import ru.campus.domain.AnswerOption;
import ru.campus.domain.Question;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuizScoringTest {
    @Test void emptyQuizCannotBeSubmitted() {
        assertThatThrownBy(() -> QuizScoring.score(List.of(), Map.of())).isInstanceOf(DomainError.class);
    }

    @Test void missingAnswerIsInvalid() {
        assertThatThrownBy(() -> QuizScoring.score(List.of(mock(Question.class)), Map.of()))
                .isInstanceOf(DomainError.class);
    }

    @Test void wrongOptionScoresZero() {
        Question question = mock(Question.class);
        AnswerOption option = mock(AnswerOption.class);
        when(question.getId()).thenReturn(7L);
        when(option.getId()).thenReturn(9L);
        when(option.isCorrect()).thenReturn(false);
        when(question.getOptions()).thenReturn(List.of(option));
        assertThat(QuizScoring.score(List.of(question), Map.of(7L,9L))).isZero();
    }
}
