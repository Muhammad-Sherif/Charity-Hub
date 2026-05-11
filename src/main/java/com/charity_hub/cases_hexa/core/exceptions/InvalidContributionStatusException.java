package com.charity_hub.cases_hexa.core.exceptions;

/**
 * Domain Exception - Hexagonal Architecture
 */
public class InvalidContributionStatusException extends RuntimeException {
    public InvalidContributionStatusException(String message) {
        super(message);
    }
}
