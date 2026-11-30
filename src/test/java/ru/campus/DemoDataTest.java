package ru.campus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.demo.DemoData;
import ru.campus.repository.CategoryRepository;
import ru.campus.repository.CourseRepository;
import ru.campus.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DemoDataTest extends TestDatabase {
    @Autowired AutowireCapableBeanFactory factory;
    DemoData demo;
    @Autowired JdbcTemplate jdbc;
    @Autowired CategoryRepository categories;
    @Autowired CourseRepository courses;
    @Autowired UserRepository users;

    @BeforeEach
    void prepareEmptyDatabase() {
        jdbc.execute("truncate table categories, tags, app_users cascade");
        demo = factory.createBean(DemoData.class);
    }

    @Test
    void repeatedStartupPreservesExistingDemo() {
        demo.run();
        assertThat(courses.count()).isOne();
        demo.run();
        assertThat(courses.count()).isOne();
        assertThat(users.count()).isEqualTo(3);
    }

    @Test
    void existingCategoryWithoutUsersIsPreserved() {
        jdbc.update("insert into categories (name) values (?)", "Базы данных");
        demo.run();
        assertThat(categories.count()).isOne();
        assertThat(users.count()).isZero();
        assertThat(courses.count()).isZero();
    }
}
