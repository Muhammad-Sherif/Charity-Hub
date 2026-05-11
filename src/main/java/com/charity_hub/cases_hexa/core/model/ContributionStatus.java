package com.charity_hub.cases_hexa.core.model;

/**
 * Domain Value Object - Hexagonal Architecture
 */
public enum ContributionStatus {
    PLEDGED,
    PAID,
    CONFIRMED;

    public boolean isPledged() {
        return this == PLEDGED;
    }

    public boolean isPaid() {
        return this == PAID;
    }

    public boolean isConfirmed() {
        return this == CONFIRMED;
    }
}
