package com.erp.security.service;

import com.erp.security.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("TenantLocationAccess")
class TenantLocationAccessTest {

    private final TenantLocationAccess access = new TenantLocationAccess();

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("scoped user: ignores mismatched requested locationId")
    void resolveForRead_rejectsMismatchedLocation() {
        UUID bound = UUID.randomUUID();
        TenantContext.setLocationId(bound);
        UUID other = UUID.randomUUID();

        assertThatThrownBy(() -> access.resolveForRead(other))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("scoped user: returns bound location when param omitted or matches")
    void resolveForRead_usesBoundLocation() {
        UUID bound = UUID.randomUUID();
        TenantContext.setLocationId(bound);

        assertThat(access.resolveForRead(null)).isEqualTo(bound);
        assertThat(access.resolveForRead(bound)).isEqualTo(bound);
    }
}
