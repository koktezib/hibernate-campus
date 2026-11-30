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
public class QuizService {
    private final Access access;
    private final CourseModuleRepository modules;
    private final QuizRepository quizzes;
    private final QuizSubmissionRepository results;

    public QuizService(Access access,
            CourseModuleRepository modules,
            QuizRepository quizzes,
            QuizSubmissionRepository results) {
        this.access = access;
        this.modules = modules;
        this.quizzes = quizzes;
        this.results = results;
    }

    public QuizPage create(long moduleId, QuizForm form) {
        CourseModule module = Access.require(modules.findById(moduleId), "Модуль");
        access.teacher(module.getCourse(), form.teacherId());
        if (quizzes.existsByModuleId(moduleId)) {
            throw new DomainError(DomainError.Kind.CONFLICT, "В модуле уже есть тест");
        }
        Quiz quiz = new Quiz(module, form.title());
        for (QuestionForm draft : form.questions()) {
            if (draft.options().stream().filter(Option::correct).count() != 1) {
                throw new DomainError(DomainError.Kind.INVALID, "У вопроса должен быть один правильный ответ");
            }
            Question question = quiz.addQuestion(draft.text());
            draft.options().forEach(o -> question.addOption(o.text(), o.correct()));
        }
        return view(quizzes.saveAndFlush(quiz));
    }

    @Transactional(readOnly = true)
    public QuizPage quiz(long id) {
        return view(Access.require(quizzes.findById(id), "Тест"));
    }

    private QuizPage view(Quiz quiz) {
        return new QuizPage(quiz.getId(), quiz.getTitle(), quiz.getQuestions().stream()
                .map(q -> new QuestionItem(q.getId(), q.getText(), q.getOptions().stream()
                        .map(o -> new Ref(o.getId(), o.getText())).toList())).toList());
    }

    public Result take(long id, Attempt form) {
        Quiz quiz = Access.require(quizzes.findById(id), "Тест");
        User student = access.participant(quiz.getModule().getCourse(), form.studentId());
        int score = QuizScoring.score(quiz.getQuestions(), form.answers());
        return Result.of(results.save(new QuizSubmission(quiz, student, score, quiz.getQuestions().size(), Instant.now())));
    }

    @Transactional(readOnly = true)
    public List<Result> transcript(long studentId) {
        access.user(studentId, Role.STUDENT);
        return results.findByStudentIdOrderById(studentId).stream().map(Result::of).toList();
    }

    @Transactional(readOnly = true)
    public List<Result> attempts(long quizId) {
        Access.require(quizzes.findById(quizId), "Тест");
        return results.findByQuizIdOrderById(quizId).stream().map(Result::of).toList();
    }
}
