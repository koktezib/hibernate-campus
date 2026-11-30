package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {}
