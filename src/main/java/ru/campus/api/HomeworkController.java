package ru.campus.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.service.HomeworkService;

@RestController
@RequestMapping("/api")
public class HomeworkController {
    private final HomeworkService service;

    public HomeworkController(HomeworkService service) {
        this.service = service;
    }

    @PostMapping("/lessons/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskItem assign(@PathVariable long id, @Valid @RequestBody Task form) {
        return service.assign(id, form);
    }

    @PostMapping("/assignments/{id}/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkItem submit(@PathVariable long id, @Valid @RequestBody Work form) {
        return service.submit(id, form);
    }

    @PatchMapping("/submissions/{id}")
    public WorkItem grade(@PathVariable long id, @Valid @RequestBody Grade form) {
        return service.grade(id, form);
    }

    @GetMapping("/assignments/{id}/submissions")
    public List<WorkItem> inbox(@PathVariable long id) {
        return service.inbox(id);
    }

    @GetMapping("/users/{id}/submissions")
    public List<WorkItem> portfolio(@PathVariable long id) {
        return service.portfolio(id);
    }
}
