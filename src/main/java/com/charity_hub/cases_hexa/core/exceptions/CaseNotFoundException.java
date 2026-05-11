package com.charity_hub.cases_hexa.core.exceptions;

/**
 * Domain Exception - Hexagonal Architecture
 */
public class CaseNotFoundException extends RuntimeException {
    public CaseNotFoundException(String message) {
        super(message);
    }
}
