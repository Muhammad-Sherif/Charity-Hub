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
 * Single responsibility: Confirm a contribution
 */
@Component
public class ConfirmContributionUseCase {
    private static final Logger logger = LoggerFactory.getLogger(ConfirmContributionUseCase.class);

    private final ICaseRepo caseRepo;

    public ConfirmContributionUseCase(ICaseRepo caseRepo) {
        this.caseRepo = caseRepo;
    }

    public Contribution handle(ConfirmContributionCommand command) {
        logger.info("Confirming contribution - ID: {}", command.contributionId());

        var contribution = caseRepo.getContributionById(command.contributionId())
                .orElseThrow(() -> new NotFoundException("Contribution not found: " + command.contributionId()));

        // Domain model handles business logic
        contribution.confirm();

        caseRepo.save(contribution);
        logger.info("Contribution confirmed successfully: {}", command.contributionId());

        return contribution;
    }

    public record ConfirmContributionCommand(UUID contributionId) {}
}
