package ru.campus.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.service.CatalogService;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping("/users")
    public List<Person> users() {
        return service.users();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public Person user(@Valid @RequestBody NewUser form) {
        return service.createUser(form);
    }

    @GetMapping("/categories")
    public List<Ref> categories() {
        return service.categories();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Ref category(@Valid @RequestBody Name form) {
        return service.category(form);
    }

    @GetMapping("/tags")
    public List<Ref> tags() {
        return service.tags();
    }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    public Ref tag(@Valid @RequestBody Name form) {
        return service.tag(form);
    }

    @GetMapping("/courses")
    public List<CourseItem> courses() {
        return service.courses();
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseItem create(@Valid @RequestBody CourseForm form) {
        return service.saveCourse(null, form);
    }

    @GetMapping("/courses/{id}")
    public CoursePage detail(@PathVariable long id) {
        return service.page(id);
    }

    @PutMapping("/courses/{id}")
    public CourseItem update(@PathVariable long id, @Valid @RequestBody CourseForm form) {
        return service.saveCourse(id, form);
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.deleteCourse(id);
    }

    @PostMapping("/courses/{id}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleItem module(@PathVariable long id, @Valid @RequestBody ModuleForm form) {
        return service.addModule(id, form);
    }

    @PostMapping("/modules/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public LessonItem lesson(@PathVariable long id, @Valid @RequestBody LessonForm form) {
        return service.addLesson(id, form);
    }

    @GetMapping("/courses/{id}/schedule")
    public List<LessonItem> schedule(@PathVariable long id) {
        return service.schedule(id);
    }
}
