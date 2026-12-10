package com.finova.config;

import com.finova.entity.User;
import com.finova.enums.Role;
import com.finova.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the initial bank manager from environment variables (FINOVA_MANAGER_EMAIL / FINOVA_MANAGER_PASSWORD).
 * Nothing is hardcoded: in production, set the variables once, start the app, then remove the password variable.
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class ManagerBootstrap implements ApplicationRunner {
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;
    private final FinovaProperties props;

    @Override
    public void run(ApplicationArguments args) {
        var m = props.getManager();
        if (m.getEmail().isBlank() || m.getPassword().isBlank() || userRepo.existsByRole(Role.BANK_MANAGER)) return;
        userRepo.save(User.builder().fullName(m.getName()).email(m.getEmail().trim().toLowerCase())
                .password(encoder.encode(m.getPassword())).role(Role.BANK_MANAGER).build());
        log.info("Initial bank manager created: {}", m.getEmail());
    }
}
