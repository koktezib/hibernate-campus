package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {}
