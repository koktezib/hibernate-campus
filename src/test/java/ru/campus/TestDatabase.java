package ru.campus;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

abstract class TestDatabase {
    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry properties) {
        String url = System.getenv("CAMPUS_TEST_URL");
        if (url == null || url.isBlank()) {
            var container = new PostgreSQLContainer<>("postgres:18");
            container.start();
            properties.add("spring.datasource.url", container::getJdbcUrl);
            properties.add("spring.datasource.username", container::getUsername);
            properties.add("spring.datasource.password", container::getPassword);
        } else {
            if (!url.endsWith("/campus_test")) {
                throw new IllegalArgumentException("CAMPUS_TEST_URL must point to a dedicated campus_test database");
            }
            properties.add("spring.datasource.url", () -> url);
            properties.add("spring.datasource.username", () -> System.getenv("CAMPUS_TEST_USER"));
            properties.add("spring.datasource.password", () -> System.getenv("CAMPUS_TEST_PASSWORD"));
        }
    }
}
