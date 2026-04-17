package ru.artwell.backend.user.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.artwell.backend.user.model.AppUserEntity;
import ru.artwell.backend.user.model.UserRole;
import ru.artwell.backend.user.persistence.AppUserRepository;

@Service
public class UserService {

    private final AppUserRepository appUserRepository;

    public UserService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Transactional
    public AppUserEntity resolveUser(String usernameHeader, String roleHeader) {
        String username = usernameHeader == null || usernameHeader.isBlank() ? "contractor-demo" : usernameHeader.trim();
        UserRole role = UserRole.fromHeader(roleHeader);

        return appUserRepository.findByUsername(username)
                .map(existingUser -> {
                    existingUser.setRole(role);
                    return existingUser;
                })
                .orElseGet(() -> {
                    AppUserEntity appUserEntity = new AppUserEntity();
                    appUserEntity.setUsername(username);
                    appUserEntity.setRole(role);
                    appUserEntity.setCreatedAt(LocalDateTime.now());
                    return appUserRepository.save(appUserEntity);
                });
    }
}
