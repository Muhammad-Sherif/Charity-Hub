package com.charity_hub.cases_hexa.core.exceptions;

/**
 * Domain Exception - Hexagonal Architecture
 */
public class ContributionNotFoundException extends RuntimeException {
    public ContributionNotFoundException(String message) {
        super(message);
    }
}
