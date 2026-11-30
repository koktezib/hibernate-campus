package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.Question;

public interface QuestionRepository extends JpaRepository<Question, Long> {}
