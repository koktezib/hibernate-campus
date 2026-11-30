package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.CourseModule;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {}
