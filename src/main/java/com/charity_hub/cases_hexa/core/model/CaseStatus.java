package com.charity_hub.cases_hexa.core.model;

/**
 * Domain Value Object - Hexagonal Architecture
 */
public enum CaseStatus {
    DRAFT,
    OPENED,
    CLOSED;

    public boolean isDraft() {
        return this == DRAFT;
    }

    public boolean isOpened() {
        return this == OPENED;
    }

    public boolean isClosed() {
        return this == CLOSED;
    }
}
