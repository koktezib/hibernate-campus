package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.Tag;

public interface TagRepository extends JpaRepository<Tag, Long> {}
