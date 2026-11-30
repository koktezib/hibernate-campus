package ru.campus.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.api.Requests.*;
import ru.campus.domain.*;
import ru.campus.repository.*;
import ru.campus.service.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@ConditionalOnProperty(name = "campus.demo", havingValue = "true")
public class DemoData implements CommandLineRunner {
    private final CatalogService catalog;
    private final EnrollmentService enrollment;
    private final HomeworkService homework;
    private final QuizService quizzes;
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final JdbcTemplate jdbc;

    public DemoData(CatalogService catalog, EnrollmentService enrollment, HomeworkService homework,
                    QuizService quizzes, UserRepository users, ProfileRepository profiles, JdbcTemplate jdbc) {
        this.catalog = catalog;
        this.enrollment = enrollment;
        this.homework = homework;
        this.quizzes = quizzes;
        this.users = users;
        this.profiles = profiles;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        jdbc.execute("select pg_advisory_xact_lock(hashtext('ru.campus.demo'))");
        boolean populated = Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists(select 1 from app_users)
                    or exists(select 1 from categories)
                    or exists(select 1 from tags)
                """, Boolean.class));
        if (populated) {
            return;
        }
        var teacher = catalog.createUser(new NewUser("Анна Соколова", "anna@example.org", Role.TEACHER));
        catalog.createUser(new NewUser("Алексей Орлов", "alex@example.org", Role.STUDENT));
        var student = catalog.createUser(new NewUser("Мария Волкова", "maria@example.org", Role.STUDENT));
        profiles.save(new Profile(users.getReferenceById(teacher.id()), "Преподаватель Java и баз данных", ""));
        var category = catalog.category(new Name("Базы данных"));
        var tag = catalog.tag(new Name("Java"));
        var course = catalog.saveCourse(null, new CourseForm("Основы Hibernate",
                "От первого JPA-маппинга до управления транзакциями и ленивой загрузкой.",
                teacher.id(), category.id(), Set.of(tag.id())));
        var first = catalog.addModule(course.id(), new ModuleForm("Сущности и связи", 1));
        var second = catalog.addModule(course.id(), new ModuleForm("Контекст персистентности", 2));
        Instant now = Instant.now();
        var lesson = catalog.addLesson(first.id(), new LessonForm("Модель предметной области",
                "Опишите сущности курса и модуля. Внешний ключ course_id хранится в таблице модулей.",
                1, now.plus(1, ChronoUnit.DAYS)));
        catalog.addLesson(second.id(), new LessonForm("Ленивая загрузка",
                "Сравните чтение коллекции внутри транзакции и после закрытия сессии.",
                1, now.plus(7, ChronoUnit.DAYS)));
        var task = homework.assign(lesson.id(), new Task(teacher.id(), "Связь курса и модулей",
                "Опишите владеющую сторону связи и приведите пример аннотации JPA.",
                now.plus(30, ChronoUnit.DAYS), 10));
        var quiz = quizzes.create(first.id(), new QuizForm(teacher.id(), "Проверка знаний по JPA", List.of(
                new QuestionForm("Какая сторона хранит внешний ключ course_id?", List.of(
                        new Option("Модуль", true), new Option("Курс", false))),
                new QuestionForm("Какая аннотация отмечает первичный ключ?", List.of(
                        new Option("@Column", false), new Option("@Id", true))))));
        enrollment.enroll(course.id(), student.id());
        var work = homework.submit(task.id(), new Work(student.id(), "Модуль владеет связью @ManyToOne."));
        homework.grade(work.id(), new Grade(teacher.id(), 10, "Верно указана владеющая сторона."));
        var questions = quiz.questions();
        quizzes.take(quiz.id(), new Attempt(student.id(), Map.of(
                questions.get(0).id(), questions.get(0).options().get(0).id(),
                questions.get(1).id(), questions.get(1).options().get(1).id())));
    }
}
