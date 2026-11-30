package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.Assignment;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {}
