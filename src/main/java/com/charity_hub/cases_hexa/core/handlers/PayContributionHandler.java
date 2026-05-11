package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.exceptions.ContributionNotFoundException;
import com.charity_hub.cases_hexa.core.model.Contribution;
import com.charity_hub.cases_hexa.core.ports.inbound.PayContributionUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.ContributionRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 */
@Component
public class PayContributionHandler implements PayContributionUseCase {
    private static final Logger logger = LoggerFactory.getLogger(PayContributionHandler.class);

    private final ContributionRepositoryPort contributionRepository;

    public PayContributionHandler(ContributionRepositoryPort contributionRepository) {
        this.contributionRepository = contributionRepository;
    }

    @Override
    public Contribution execute(PayContributionCommand command) {
        logger.info("Paying contribution - ID: {}", command.contributionId());

        Contribution contribution = contributionRepository.findById(UUID.fromString(command.contributionId()))
                .orElseThrow(() -> new ContributionNotFoundException("Contribution not found: " + command.contributionId()));

        // Domain model handles business logic
        contribution.pay(command.paymentProof());

        contributionRepository.save(contribution);

        logger.info("Contribution paid successfully: {}", command.contributionId());
        return contribution;
    }
}
