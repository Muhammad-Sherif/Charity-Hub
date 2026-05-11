package com.charity_hub.cases_hexa.core.exceptions;

/**
 * Domain Exception - Hexagonal Architecture
 */
public class CannotDeleteCaseException extends RuntimeException {
    public CannotDeleteCaseException(String message) {
        super(message);
    }
}
