package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.exceptions.CaseNotFoundException;
import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.model.Contribution;
import com.charity_hub.cases_hexa.core.ports.inbound.ContributeUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.CaseRepositoryPort;
import com.charity_hub.cases_hexa.core.ports.outbound.ContributionRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 */
@Component
public class ContributeHandler implements ContributeUseCase {
    private static final Logger logger = LoggerFactory.getLogger(ContributeHandler.class);

    private final CaseRepositoryPort caseRepository;
    private final ContributionRepositoryPort contributionRepository;

    public ContributeHandler(CaseRepositoryPort caseRepository,
                             ContributionRepositoryPort contributionRepository) {
        this.caseRepository = caseRepository;
        this.contributionRepository = contributionRepository;
    }

    @Override
    public Contribution execute(ContributeCommand command) {
        logger.info("Creating contribution - CaseCode: {}, ContributorId: {}, Amount: {}",
                command.caseCode(), command.contributorId(), command.amount());

        Case caseModel = caseRepository.findById(command.caseCode())
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + command.caseCode()));

        // Domain model handles business logic and creates contribution
        Contribution contribution = caseModel.contribute(command.contributorId(), command.amount());

        contributionRepository.save(contribution);

        logger.info("Contribution created successfully - ID: {}", contribution.getId());
        return contribution;
    }
}
