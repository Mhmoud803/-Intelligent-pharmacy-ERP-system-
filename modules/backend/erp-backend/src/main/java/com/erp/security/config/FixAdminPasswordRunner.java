package com.erp.security.config;

import com.erp.security.entity.AuthUser;
import com.erp.security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class FixAdminPasswordRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        String adminEmail = "admin@local.erp";
        Optional<AuthUser> adminOpt = userRepository.findByEmail(adminEmail);
        
        if (adminOpt.isPresent()) {
            AuthUser admin = adminOpt.get();
            log.info("Found admin user {}. Updating password...", adminEmail);
            admin.setPassword(passwordEncoder.encode("123456"));
            userRepository.save(admin);
            log.info("Admin password updated successfully.");
        } else {
            log.warn("Admin user {} not found. Could not update password.", adminEmail);
        }
    }
}
