package com.charity_hub.cases_hexa.core.exceptions;

/**
 * Domain Exception - Hexagonal Architecture
 */
public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
