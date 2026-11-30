package ru.campus.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.service.QuizService;

@RestController
@RequestMapping("/api")
public class QuizController {
    private final QuizService service;

    public QuizController(QuizService service) {
        this.service = service;
    }

    @PostMapping("/modules/{id}/quiz")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizPage create(@PathVariable long id, @Valid @RequestBody QuizForm form) {
        return service.create(id, form);
    }

    @GetMapping("/quizzes/{id}")
    public QuizPage page(@PathVariable long id) {
        return service.quiz(id);
    }

    @PostMapping("/quizzes/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public Result take(@PathVariable long id, @Valid @RequestBody Attempt form) {
        return service.take(id, form);
    }

    @GetMapping("/quizzes/{id}/attempts")
    public List<Result> attempts(@PathVariable long id) {
        return service.attempts(id);
    }

    @GetMapping("/users/{id}/results")
    public List<Result> results(@PathVariable long id) {
        return service.transcript(id);
    }
}
