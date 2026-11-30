package ru.campus;

import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.domain.*;
import ru.campus.repository.*;
import ru.campus.service.*;
import java.time.Instant;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class CampusIntegrationTest extends TestDatabase {
    @Autowired CatalogService catalog;
    @Autowired EnrollmentService participation;
    @Autowired HomeworkService homework;
    @Autowired QuizService quizzes;
    @Autowired CourseRepository courses;
    @Autowired CourseModuleRepository modules;
    @Autowired LessonRepository lessons;
    @Autowired UserRepository users;
    @Autowired CategoryRepository categories;
    @Autowired TagRepository tags;
    @Autowired QuizRepository quizRepository;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc http;
    Person teacher, student;
    Ref category, tag;
    CourseItem course;
    ModuleItem module;
    LessonItem lesson;

    @BeforeEach
    void fixture() {
        String key = UUID.randomUUID().toString();
        teacher = catalog.createUser(new NewUser("Преподаватель", key + "t@example.org", Role.TEACHER));
        student = catalog.createUser(new NewUser("Студент", key + "s@example.org", Role.STUDENT));
        category = catalog.category(new Name("Категория " + key));
        tag = catalog.tag(new Name("Тег " + key));
        course = catalog.saveCourse(null, form("Hibernate"));
        module = catalog.addModule(course.id(), new ModuleForm("Связи", 1));
        lesson = catalog.addLesson(module.id(), new LessonForm("Маппинг", "Материал", 1, Instant.now()));
    }

    CourseForm form(String title) {
        return new CourseForm(title, "Описание", teacher.id(), category.id(), Set.of(tag.id()));
    }

    TaskItem task() {
        return homework.assign(lesson.id(), new Task(teacher.id(), "Практика", "Пример", Instant.now().plusSeconds(3600), 10));
    }

    QuizPage quiz() {
        return quizzes.create(module.id(), new QuizForm(teacher.id(), "Тест", List.of(
                new QuestionForm("Вопрос A", List.of(new Option("A", true), new Option("B", false))),
                new QuestionForm("Вопрос B", List.of(new Option("C", false), new Option("D", true))))));
    }

    @Test void schemaContainsAllDomainAndJoinTables() {
        var tables = jdbc.queryForList("select table_name from information_schema.tables where table_schema=current_schema()", String.class);
        assertThat(tables).contains("app_users","profiles","courses","course_modules","lessons","categories","tags",
                "course_tag","enrollments","assignments","submissions","quizzes","questions","answer_options",
                "quiz_submissions","course_reviews");
    }

    @Test void cascadePersistsHierarchy() {
        Course draft = new Course("Каскад", "Проверка", categories.findById(category.id()).orElseThrow(),
                users.findById(teacher.id()).orElseThrow());
        draft.addModule("Модуль", 1).addLesson("Урок", "Текст", 1, Instant.now());
        long id = courses.saveAndFlush(draft).getId();
        assertThat(catalog.page(id).modules().getFirst().lessons().getFirst().title()).isEqualTo("Урок");
    }

    @Test void detachedCollectionIsLazy() {
        var detached = courses.findById(course.id()).orElseThrow();
        assertThatThrownBy(() -> detached.getModules().size()).isInstanceOf(LazyInitializationException.class);
    }

    @Test void pageMaterializesOrderedModulesInsideTransaction() {
        catalog.addModule(course.id(), new ModuleForm("Третий", 3));
        catalog.addModule(course.id(), new ModuleForm("Второй", 2));
        assertThat(catalog.page(course.id()).modules()).extracting(ModuleItem::position).containsExactly(1,2,3);
    }

    @Test void courseUpdateIsPersisted() {
        catalog.saveCourse(course.id(), form("Продвинутый курс"));
        assertThat(catalog.page(course.id()).course().title()).isEqualTo("Продвинутый курс");
    }

    @Test void deleteDraftRemovesOwnedContentAndKeepsSharedRecords() {
        task();
        QuizPage quiz = quiz();
        catalog.deleteCourse(course.id());
        assertThat(modules.existsById(module.id())).isFalse();
        assertThat(lessons.existsById(lesson.id())).isFalse();
        assertThat(quizRepository.existsById(quiz.id())).isFalse();
        assertThat(tags.existsById(tag.id())).isTrue();
        assertThat(users.existsById(teacher.id())).isTrue();
    }

    @Test void enrollmentWithdrawalAndReenrollment() {
        participation.enroll(course.id(), student.id());
        assertThat(participation.courses(student.id())).containsExactly(course);
        participation.withdraw(course.id(), student.id());
        assertThat(participation.students(course.id())).isEmpty();
        participation.enroll(course.id(), student.id());
        assertThat(participation.students(course.id())).containsExactly(student);
    }

    @Test void duplicateEnrollmentIsConflict() throws Exception {
        participation.enroll(course.id(), student.id());
        http.perform(post("/api/courses/{id}/enrollments/{user}", course.id(), student.id()))
                .andExpect(status().isConflict());
    }

    @Test void enrollmentHistoryProtectsCourseAfterWithdrawal() {
        participation.enroll(course.id(), student.id());
        participation.withdraw(course.id(), student.id());
        assertThatThrownBy(() -> catalog.deleteCourse(course.id())).isInstanceOf(DomainError.class);
        assertThat(courses.existsById(course.id())).isTrue();
    }

    @Test void teacherCannotEnrollAsStudent() {
        assertThatThrownBy(() -> participation.enroll(course.id(), teacher.id())).isInstanceOf(DomainError.class);
    }

    @Test void submissionRequiresEnrollment() {
        long id = task().id();
        assertThatThrownBy(() -> homework.submit(id, new Work(student.id(),"Решение"))).isInstanceOf(DomainError.class);
    }

    @Test void gradeShowsUpInStudentPortfolio() {
        participation.enroll(course.id(), student.id());
        var task = task();
        var work = homework.submit(task.id(), new Work(student.id(),"Решение"));
        homework.grade(work.id(), new Grade(teacher.id(), 8, "Хорошо"));
        assertThat(homework.inbox(task.id())).hasSize(1);
        assertThat(homework.portfolio(student.id()).getFirst().score()).isEqualTo(8);
        assertThatThrownBy(() -> homework.submit(task.id(), new Work(student.id(),"Дубль"))).isInstanceOf(DomainError.class);
    }

    @Test void gradingEnforcesTeacherAndMaximum() {
        participation.enroll(course.id(), student.id());
        var work = homework.submit(task().id(), new Work(student.id(),"Решение"));
        assertThatThrownBy(() -> homework.grade(work.id(), new Grade(student.id(), 5, ""))).isInstanceOf(DomainError.class);
        assertThatThrownBy(() -> homework.grade(work.id(), new Grade(teacher.id(), 11, ""))).isInstanceOf(DomainError.class);
        assertThat(homework.portfolio(student.id()).getFirst().score()).isNull();
    }

    @Test void quizComputesAndPersistsPartialScore() {
        participation.enroll(course.id(), student.id());
        var quiz = quiz();
        var a = quiz.questions().getFirst();
        var b = quiz.questions().getLast();
        var result = quizzes.take(quiz.id(), new Attempt(student.id(), Map.of(a.id(),a.options().getFirst().id(),
                b.id(),b.options().getFirst().id())));
        assertThat(result.score()).isEqualTo(1);
        assertThat(result.total()).isEqualTo(2);
        assertThat(quizzes.attempts(quiz.id())).extracting(Result::id).containsExactly(result.id());
        assertThat(quizzes.transcript(student.id())).extracting(Result::id).containsExactly(result.id());
    }

    @Test void foreignChoiceRollsBackAttempt() {
        participation.enroll(course.id(), student.id());
        var quiz = quiz();
        var a = quiz.questions().getFirst();
        var b = quiz.questions().getLast();
        long foreign = b.options().getFirst().id();
        assertThatThrownBy(() -> quizzes.take(quiz.id(), new Attempt(student.id(),Map.of(a.id(),foreign,b.id(),foreign))))
                .isInstanceOf(DomainError.class);
        assertThat(quizzes.attempts(quiz.id())).isEmpty();
    }

    @Test void quizHttpResponseHidesCorrectAnswers() throws Exception {
        http.perform(get("/api/quizzes/{id}",quiz().id())).andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].options[0].name").exists())
                .andExpect(jsonPath("$..correct").doesNotExist());
    }

    @Test void missingCourseReturns404() throws Exception {
        http.perform(get("/api/courses/99999999")).andExpect(status().isNotFound());
    }

    @Test void invalidEmailReturns400() throws Exception {
        http.perform(post("/api/users").contentType("application/json")
                .content("{\"name\":\"User\",\"email\":\"broken\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test void reviewRequiresEnrollmentAndIsReadable() {
        participation.enroll(course.id(), student.id());
        participation.review(course.id(),new ReviewForm(student.id(),5,"Понравилось"));
        assertThat(participation.reviews(course.id())).extracting(Review::rating).containsExactly(5);
    }
}
