package com.erp.inventory.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final InventoryGlobalExceptionHandler handler = new InventoryGlobalExceptionHandler();

    @Test
    void handleNotFound_returns404AndMessage() {
        ResponseEntity<java.util.Map<String, String>> result =
                handler.handleNotFound(new NotFoundException("Product not found: 1"));

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getBody()).containsEntry("message", "Product not found: 1");
    }

    @Test
    void handleConflict_returns409AndMessage() {
        ResponseEntity<java.util.Map<String, String>> result =
                handler.handleConflict(new ConflictException("Duplicate request"));

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(result.getBody()).containsEntry("message", "Duplicate request");
    }

    @Test
    void handleIllegalState_returns422AndMessage() {
        ResponseEntity<java.util.Map<String, String>> result =
                handler.handleIllegalState(new IllegalStateException("Cannot delete"));

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(result.getBody()).containsEntry("message", "Cannot delete");
    }
}
