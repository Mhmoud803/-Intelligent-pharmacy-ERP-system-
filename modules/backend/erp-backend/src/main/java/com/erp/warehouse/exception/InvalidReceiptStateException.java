package com.erp.warehouse.exception;

public class InvalidReceiptStateException extends RuntimeException {
    public InvalidReceiptStateException(String message) {
        super(message);
    }
}
