package ru.campus.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.service.EnrollmentService;

@RestController
@RequestMapping("/api")
public class ParticipationController {
    private final EnrollmentService service;

    public ParticipationController(EnrollmentService service) {
        this.service = service;
    }

    @PostMapping("/courses/{id}/enrollments/{studentId}")
    @ResponseStatus(HttpStatus.CREATED)
    public void enroll(@PathVariable long id, @PathVariable long studentId) {
        service.enroll(id, studentId);
    }

    @DeleteMapping("/courses/{id}/enrollments/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@PathVariable long id, @PathVariable long studentId) {
        service.withdraw(id, studentId);
    }

    @GetMapping("/courses/{id}/students")
    public List<Person> students(@PathVariable long id) {
        return service.students(id);
    }

    @GetMapping("/users/{id}/courses")
    public List<CourseItem> courses(@PathVariable long id) {
        return service.courses(id);
    }

    @GetMapping("/courses/{id}/reviews")
    public List<Review> reviews(@PathVariable long id) {
        return service.reviews(id);
    }

    @PostMapping("/courses/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Review review(@PathVariable long id, @Valid @RequestBody ReviewForm form) {
        return service.review(id, form);
    }
}
