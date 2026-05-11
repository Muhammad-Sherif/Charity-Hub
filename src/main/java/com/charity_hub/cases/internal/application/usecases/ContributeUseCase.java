package com.charity_hub.cases.internal.application.usecases;

import com.charity_hub.cases.internal.domain.contracts.ICaseRepo;
import com.charity_hub.cases.internal.domain.model.Case.CaseCode;
import com.charity_hub.cases.internal.domain.model.Contribution.Contribution;
import com.charity_hub.shared.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * USE CASE HANDLER - Hexagonal Architecture Style
 * Single responsibility: Create a contribution
 */
@Component
public class ContributeUseCase {
    private static final Logger logger = LoggerFactory.getLogger(ContributeUseCase.class);

    private final ICaseRepo caseRepo;

    public ContributeUseCase(ICaseRepo caseRepo) {
        this.caseRepo = caseRepo;
    }

    public Contribution handle(ContributeCommand command) {
        logger.info("Creating contribution - CaseCode: {}, ContributorId: {}, Amount: {}",
                command.caseCode(), command.contributorId(), command.amount());

        var case_ = caseRepo.getByCode(new CaseCode(command.caseCode()))
                .orElseThrow(() -> new NotFoundException("Case not found: " + command.caseCode()));

        // Domain model handles business logic
        var contribution = case_.contribute(command.contributorId(), command.amount());

        caseRepo.save(case_);
        logger.info("Contribution created successfully - ID: {}", contribution.getId());

        return contribution;
    }

    public record ContributeCommand(
            int caseCode,
            UUID contributorId,
            int amount
    ) {}
}
