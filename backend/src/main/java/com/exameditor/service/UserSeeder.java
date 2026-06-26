package com.exameditor.service;

import com.exameditor.model.User;
import com.exameditor.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.DependsOn;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@DependsOn("permissionSeeder")
public class UserSeeder {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    public void seed() {
        if (userRepository.count() > 0) return;

        var admin = new User(
                null,
                "admin",
                passwordEncoder.encode("admin123"),
                "超级管理员",
                "SUPER_ADMIN"
        );
        userRepository.save(admin);
    }
}
