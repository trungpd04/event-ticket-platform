package com.trungpd.eventticketprocess.job;

import com.trungpd.eventticketprocess.domain.Role;
import com.trungpd.eventticketprocess.domain.User;
import com.trungpd.eventticketprocess.domain.UserStatus;
import com.trungpd.eventticketprocess.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);
    private final UserRepository userRepository;
    private final boolean enabled;
    private final String email;
    private final String password;
    private final String fullName;

    public AdminSeeder(
            UserRepository userRepository,
            @Value("${app.admin-seeder.enabled:false}") boolean enabled,
            @Value("${app.admin-seeder.email:admin@example.com}") String email,
            @Value("${app.admin-seeder.password:}") String password,
            @Value("${app.admin-seeder.full-name:System Admin}") String fullName) {
        this.userRepository = userRepository;
        this.enabled = enabled;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    public void run(String... args) {
        if (!enabled || password.isBlank()) {
            return;
        }
        if (userRepository.existsByEmail(email)) return;
        User admin = new User();
        admin.setEmail(email);
        admin.setPasswordHash(new BCryptPasswordEncoder().encode(password));
        admin.setFullName(fullName);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setRoles(Set.of(Role.ADMIN));
        userRepository.save(admin);
        log.info("Admin account created: {}", email);
    }
}
