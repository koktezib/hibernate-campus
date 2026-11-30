package ru.campus.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.domain.*;
import ru.campus.repository.*;
import java.util.*;
import org.springframework.data.domain.Sort;

@Service
@Transactional
public class CatalogService {
    private final UserRepository users;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final CourseRepository courses;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final QuizRepository quizzes;
    private final EnrollmentRepository enrollments;
    private final Access access;

    public CatalogService(UserRepository users,
            CategoryRepository categories,
            TagRepository tags,
            CourseRepository courses,
            CourseModuleRepository modules,
            LessonRepository lessons,
            QuizRepository quizzes,
            EnrollmentRepository enrollments,
            Access access) {
        this.users = users;
        this.categories = categories;
        this.tags = tags;
        this.courses = courses;
        this.modules = modules;
        this.lessons = lessons;
        this.quizzes = quizzes;
        this.enrollments = enrollments;
        this.access = access;
    }

    public Person createUser(NewUser form) {
        return Person.of(users.save(new User(form.name().strip(), form.email().strip().toLowerCase(Locale.ROOT), form.role())));
    }

    @Transactional(readOnly = true)
    public List<Person> users() {
        return users.findAll(Sort.by("id")).stream().map(Person::of).toList();
    }

    public Ref category(Name form) {
        Category c = categories.save(new Category(form.name().strip()));
        return new Ref(c.getId(), c.getName());
    }

    public Ref tag(Name form) {
        Tag t = tags.save(new Tag(form.name().strip()));
        return new Ref(t.getId(), t.getName());
    }

    @Transactional(readOnly = true)
    public List<Ref> categories() {
        return categories.findAll(Sort.by("name")).stream().map(c -> new Ref(c.getId(), c.getName())).toList();
    }

    @Transactional(readOnly = true)
    public List<Ref> tags() {
        return tags.findAll(Sort.by("name")).stream().map(t -> new Ref(t.getId(), t.getName())).toList();
    }

    public CourseItem saveCourse(Long id, CourseForm form) {
        User teacher = access.user(form.teacherId(), Role.TEACHER);
        Category category = Access.require(categories.findById(form.categoryId()), "Категория");
        Set<Tag> selected = new LinkedHashSet<>(tags.findAllById(form.tagIds()));
        if (selected.size() != form.tagIds().size()) {
            throw new DomainError(DomainError.Kind.MISSING, "Тег не найден");
        }
        Course course = id == null ? new Course(form.title(), form.description(), category, teacher) : access.lockCourse(id);
        course.revise(form.title(), form.description(), category, teacher, selected);
        return CourseItem.of(courses.save(course));
    }

    @Transactional(readOnly = true)
    public List<CourseItem> courses() {
        return courses.findAll(Sort.by("id")).stream().map(CourseItem::of).toList();
    }

    @Transactional(readOnly = true)
    public CoursePage page(long id) {
        Course course = Access.require(courses.findById(id), "Курс");
        return new CoursePage(CourseItem.of(course),
                course.getTags().stream().map(t -> new Ref(t.getId(), t.getName())).toList(),
                course.getModules().stream().sorted(Comparator.comparingInt(CourseModule::getPosition))
                        .map(ModuleItem::of).toList(),
                quizzes.findByModuleCourseIdOrderById(id).stream().map(q -> new Ref(q.getId(), q.getTitle())).toList());
    }

    public void deleteCourse(long id) {
        Course course = access.lockCourse(id);
        if (enrollments.existsByCourseId(id)) {
            throw new DomainError(DomainError.Kind.CONFLICT, "У курса есть история записей студентов");
        }
        quizzes.deleteAll(quizzes.findByModuleCourseIdOrderById(id));
        quizzes.flush();
        courses.delete(course);
    }

    public ModuleItem addModule(long courseId, ModuleForm form) {
        Course course = access.lockCourse(courseId);
        return ModuleItem.of(modules.save(course.addModule(form.title(), form.position())));
    }

    public LessonItem addLesson(long moduleId, LessonForm form) {
        CourseModule module = Access.require(modules.findById(moduleId), "Модуль");
        return LessonItem.of(lessons.save(module.addLesson(form.title(), form.content(), form.position(), form.scheduledAt())));
    }

    @Transactional(readOnly = true)
    public List<LessonItem> schedule(long courseId) {
        Access.require(courses.findById(courseId), "Курс");
        return lessons.findByModuleCourseIdOrderByScheduledAtAscIdAsc(courseId).stream().map(LessonItem::of).toList();
    }
}
