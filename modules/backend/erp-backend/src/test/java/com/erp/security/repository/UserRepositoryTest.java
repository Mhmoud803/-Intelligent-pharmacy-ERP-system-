package com.erp.security.repository;

import com.erp.security.entity.AuthUser;
import com.erp.security.model.RoleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Test
    void saveAndFindByEmail_Success() {
        // 1. Save a User entity with ROLE_PHARMACIST and a BCrypt hashed password
        AuthUser user = AuthUser.builder()
                .email("pharmacist@example.com")
                .password("$2a$10$T8Z6z7E9n/...DummyBcryptHash")
                .role(RoleType.ROLE_PHARMACIST)
                .build();

        entityManager.persist(user);
        entityManager.flush();
        entityManager.clear();

        // 2. Verify findByEmail correctly retrieves the user and Role maps correctly
        Optional<AuthUser> foundUser = userRepository.findByEmail("pharmacist@example.com");

        assertThat(foundUser).isPresent();
        assertThat(foundUser.get().getEmail()).isEqualTo("pharmacist@example.com");
        assertThat(foundUser.get().getRole()).isEqualTo(RoleType.ROLE_PHARMACIST);
        assertThat(foundUser.get().getPassword()).startsWith("$2a$10$");
    }
}
