package com.erp.security.config;

import com.erp.security.entity.AuthUser;
import com.erp.security.model.RoleType;
import com.erp.security.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String defaultPassword = passwordEncoder.encode("123456");

        String adminLocalPassword = passwordEncoder.encode("pass1234");

        List<AuthUser> usersToSeed = List.of(
            AuthUser.builder().email("admin@erp.com").password(defaultPassword).role(RoleType.ROLE_ADMIN).build(),
            AuthUser.builder().email("admin@local.erp").password(adminLocalPassword).role(RoleType.ROLE_ADMIN).build(),
            AuthUser.builder().email("pharmacist@erp.com").password(defaultPassword).role(RoleType.ROLE_PHARMACIST).build(),
            AuthUser.builder().email("inventory@erp.com").password(defaultPassword).role(RoleType.ROLE_INVENTORY_MANAGER).build(),
            AuthUser.builder().email("warehouse@erp.com").password(defaultPassword).role(RoleType.ROLE_WAREHOUSE_CLERK).build(),
            AuthUser.builder().email("finance@erp.com").password(defaultPassword).role(RoleType.ROLE_FINANCIAL_MANAGER).build(),
            AuthUser.builder().email("purchases@erp.com").password(defaultPassword).role(RoleType.ROLE_PURCHASES_OFFICER).build()
        );

        for (AuthUser user : usersToSeed) {
            if (userRepository.findByEmail(user.getEmail()).isEmpty()) {
                userRepository.save(user);
            }
        }
    }
}
