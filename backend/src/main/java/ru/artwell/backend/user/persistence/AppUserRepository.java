package ru.artwell.backend.user.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.artwell.backend.user.model.AppUserEntity;

public interface AppUserRepository extends JpaRepository<AppUserEntity, Long> {

    Optional<AppUserEntity> findByUsername(String username);
}
