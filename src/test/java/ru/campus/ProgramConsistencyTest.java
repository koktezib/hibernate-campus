package ru.campus;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.LessonItem;
import ru.campus.api.Views.ModuleItem;
import ru.campus.domain.Role;
import ru.campus.service.CatalogService;
import ru.campus.service.HomeworkService;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProgramConsistencyTest extends TestDatabase {
    @Autowired CatalogService catalog;
    @Autowired HomeworkService homework;
    @Autowired EntityManager em;

    @Test void programReflectsChangesInTheSameTransactionAndAfterReload() {
        var teacher = catalog.createUser(new NewUser("Teacher", "program@example.org", Role.TEACHER));
        var category = catalog.category(new Name("Program consistency"));
        var course = catalog.saveCourse(null, new CourseForm("JPA", "Hibernate", teacher.id(), category.id(), Set.of()));
        catalog.addModule(course.id(), new ModuleForm("Second", 2));
        em.flush();
        em.clear();

        var module = catalog.addModule(course.id(), new ModuleForm("First", 1));
        var before = catalog.page(course.id());
        assertThat(before.modules()).extracting(ModuleItem::position).containsExactly(1, 2);
        catalog.addLesson(module.id(), new LessonForm("Second", "Material", 2, Instant.now()));
        var lesson = catalog.addLesson(module.id(), new LessonForm("First", "Material", 1, Instant.now()));
        var updated = catalog.page(course.id());
        assertThat(updated.modules().getFirst().lessons()).extracting(LessonItem::position).containsExactly(1, 2);
        var task = homework.assign(lesson.id(), new Task(teacher.id(), "Practice", "Exercise",
                Instant.now().plusSeconds(3600), 10));
        var after = catalog.page(course.id());
        assertThat(after.modules().getFirst().lessons().getFirst().assignments()).containsExactly(task);
        em.flush();
        em.clear();
        var reloaded = catalog.page(course.id());
        assertThat(reloaded.modules()).extracting(ModuleItem::position).containsExactly(1, 2);
        var persistedLessons = reloaded.modules().getFirst().lessons();
        assertThat(persistedLessons).extracting(LessonItem::position).containsExactly(1, 2);
        assertThat(persistedLessons.getFirst().assignments()).extracting("id").containsExactly(task.id());
    }
}
