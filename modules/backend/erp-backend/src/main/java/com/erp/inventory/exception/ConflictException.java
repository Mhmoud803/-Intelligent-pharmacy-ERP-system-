package com.erp.inventory.exception;

/**
 * Thrown when an operation would violate a business rule (e.g. duplicate resource).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
