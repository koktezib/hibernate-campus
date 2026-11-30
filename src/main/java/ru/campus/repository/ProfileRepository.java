package ru.campus.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.campus.domain.Profile;

public interface ProfileRepository extends JpaRepository<Profile, Long> {}
