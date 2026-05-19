package com.erp.odoo.exception;

/**
 * Wraps failures from Odoo XML-RPC calls.
 */
public class OdooRpcException extends RuntimeException {

    public OdooRpcException(String message) {
        super(message);
    }

    public OdooRpcException(String message, Throwable cause) {
        super(message, cause);
    }
}
