package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.ports.inbound.CreateCaseUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.CaseRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 * Implements INBOUND PORT (use case)
 * Uses OUTBOUND PORT (repository)
 * Orchestrates domain logic
 */
@Component
public class CreateCaseHandler implements CreateCaseUseCase {
    private static final Logger logger = LoggerFactory.getLogger(CreateCaseHandler.class);

    private final CaseRepositoryPort caseRepository;

    public CreateCaseHandler(CaseRepositoryPort caseRepository) {
        this.caseRepository = caseRepository;
    }

    @Override
    public Case execute(CreateCaseCommand command) {
        logger.info("Creating new case - Title: {}, Goal: {}, Publish: {}",
                command.title(), command.goal(), command.publish());

        int caseCode = caseRepository.generateNextCaseCode();

        // Domain model handles business logic
        Case newCase = Case.createNew(
                caseCode,
                command.title(),
                command.description(),
                command.goal(),
                command.publish(),
                command.acceptZakat(),
                command.documents()
        );

        caseRepository.save(newCase);

        logger.info("Case created successfully - CaseCode: {}", caseCode);
        return newCase;
    }
}
