package com.charity_hub.cases_hexa.core.exceptions;

/**
 * Domain Exception - Hexagonal Architecture
 */
public class CannotContributeException extends RuntimeException {
    public CannotContributeException(String message) {
        super(message);
    }
}
