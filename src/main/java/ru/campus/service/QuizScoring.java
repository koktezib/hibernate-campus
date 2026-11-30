package ru.campus.service;

import java.util.List;
import java.util.Map;
import ru.campus.domain.Question;
import ru.campus.domain.AnswerOption;

final class QuizScoring {
    private QuizScoring() {}

    static int score(List<Question> questions, Map<Long, Long> answers) {
        if (questions.isEmpty() || answers.size() != questions.size()) {
            throw new DomainError(DomainError.Kind.INVALID, "Ответьте на каждый вопрос теста");
        }
        int score = 0;
        for (Question question : questions) {
            Long choice = answers.get(question.getId());
            AnswerOption selected = question.getOptions().stream()
                    .filter(o -> o.getId().equals(choice)).findFirst()
                    .orElseThrow(() -> new DomainError(DomainError.Kind.INVALID, "Вариант не принадлежит вопросу"));
            if (selected.isCorrect()) {
                score++;
            }
        }
        return score;
    }
}
