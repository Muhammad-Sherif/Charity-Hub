package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.exceptions.ContributionNotFoundException;
import com.charity_hub.cases_hexa.core.model.Contribution;
import com.charity_hub.cases_hexa.core.ports.inbound.ConfirmContributionUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.ContributionRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 */
@Component
public class ConfirmContributionHandler implements ConfirmContributionUseCase {
    private static final Logger logger = LoggerFactory.getLogger(ConfirmContributionHandler.class);

    private final ContributionRepositoryPort contributionRepository;

    public ConfirmContributionHandler(ContributionRepositoryPort contributionRepository) {
        this.contributionRepository = contributionRepository;
    }

    @Override
    public Contribution execute(ConfirmContributionCommand command) {
        logger.info("Confirming contribution - ID: {}", command.contributionId());

        Contribution contribution = contributionRepository.findById(UUID.fromString(command.contributionId()))
                .orElseThrow(() -> new ContributionNotFoundException("Contribution not found: " + command.contributionId()));

        // Domain model handles business logic
        contribution.confirm();

        contributionRepository.save(contribution);

        logger.info("Contribution confirmed successfully: {}", command.contributionId());
        return contribution;
    }
}
