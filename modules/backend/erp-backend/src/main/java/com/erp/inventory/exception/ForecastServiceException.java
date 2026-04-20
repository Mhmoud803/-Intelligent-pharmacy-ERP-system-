package com.erp.inventory.exception;

public class ForecastServiceException extends RuntimeException {

    private final int statusCode;
    private final String responseBody;

    public ForecastServiceException(int statusCode, String message, String responseBody, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getResponseBody() {
        return responseBody;
    }
}
