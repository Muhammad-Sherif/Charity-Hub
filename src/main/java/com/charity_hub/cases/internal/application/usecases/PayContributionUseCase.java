package com.charity_hub.cases.internal.application.usecases;

import com.charity_hub.cases.internal.domain.contracts.ICaseRepo;
import com.charity_hub.cases.internal.domain.model.Contribution.Contribution;
import com.charity_hub.shared.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * USE CASE HANDLER - Hexagonal Architecture Style
 * Single responsibility: Pay a contribution
 */
@Component
public class PayContributionUseCase {
    private static final Logger logger = LoggerFactory.getLogger(PayContributionUseCase.class);

    private final ICaseRepo caseRepo;

    public PayContributionUseCase(ICaseRepo caseRepo) {
        this.caseRepo = caseRepo;
    }

    public Contribution handle(PayContributionCommand command) {
        logger.info("Paying contribution - ID: {}", command.contributionId());

        var contribution = caseRepo.getContributionById(command.contributionId())
                .orElseThrow(() -> new NotFoundException("Contribution not found: " + command.contributionId()));

        // Domain model handles business logic
        contribution.pay(command.paymentProof());

        caseRepo.save(contribution);
        logger.info("Contribution paid successfully: {}", command.contributionId());

        return contribution;
    }

    public record PayContributionCommand(
            UUID contributionId,
            String paymentProof
    ) {}
}
