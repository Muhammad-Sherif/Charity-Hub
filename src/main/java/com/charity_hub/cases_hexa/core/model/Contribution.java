package com.charity_hub.cases_hexa.core.model;

import com.charity_hub.cases_hexa.core.exceptions.InvalidContributionStatusException;

import java.util.Date;
import java.util.UUID;

/**
 * Domain Model - Hexagonal Architecture
 * Rich domain model with business logic
 */
public class Contribution {
    private final UUID id;
    private final UUID contributorId;
    private final Integer caseCode;
    private final Integer amount;
    private ContributionStatus status;
    private String paymentProof;
    private final Date createdAt;

    // Private constructor
    private Contribution(UUID id, UUID contributorId, Integer caseCode, Integer amount,
                         ContributionStatus status, String paymentProof, Date createdAt) {
        this.id = id;
        this.contributorId = contributorId;
        this.caseCode = caseCode;
        this.amount = amount;
        this.status = status;
        this.paymentProof = paymentProof;
        this.createdAt = createdAt;
    }

    // Factory method for new contribution
    public static Contribution createNew(UUID contributorId, Integer caseCode, Integer amount) {
        return new Contribution(UUID.randomUUID(), contributorId, caseCode, amount,
                ContributionStatus.PLEDGED, null, new Date());
    }

    // Factory method for reconstruction
    public static Contribution reconstruct(UUID id, UUID contributorId, Integer caseCode,
                                           Integer amount, ContributionStatus status,
                                           String paymentProof, Date createdAt) {
        return new Contribution(id, contributorId, caseCode, amount, status, paymentProof, createdAt);
    }

    // Business logic: Pay contribution
    public void pay(String paymentProof) {
        if (!status.isPledged()) {
            throw new InvalidContributionStatusException("Can only pay contributions in PLEDGED status");
        }
        this.status = ContributionStatus.PAID;
        this.paymentProof = paymentProof;
    }

    // Business logic: Confirm contribution
    public void confirm() {
        if (!status.isPaid()) {
            throw new InvalidContributionStatusException("Can only confirm contributions in PAID status");
        }
        this.status = ContributionStatus.CONFIRMED;
    }

    // Getters
    public UUID getId() {
        return id;
    }

    public UUID getContributorId() {
        return contributorId;
    }

    public Integer getCaseCode() {
        return caseCode;
    }

    public Integer getAmount() {
        return amount;
    }

    public ContributionStatus getStatus() {
        return status;
    }

    public String getPaymentProof() {
        return paymentProof;
    }

    public Date getCreatedAt() {
        return createdAt;
    }
}
