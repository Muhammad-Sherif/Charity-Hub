package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.exceptions.CaseNotFoundException;
import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.ports.inbound.UpdateCaseUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.CaseRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 */
@Component
public class UpdateCaseHandler implements UpdateCaseUseCase {
    private static final Logger logger = LoggerFactory.getLogger(UpdateCaseHandler.class);

    private final CaseRepositoryPort caseRepository;

    public UpdateCaseHandler(CaseRepositoryPort caseRepository) {
        this.caseRepository = caseRepository;
    }

    @Override
    public Case execute(UpdateCaseCommand command) {
        logger.info("Updating case: {}", command.caseCode());

        Case caseModel = caseRepository.findById(command.caseCode())
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + command.caseCode()));

        // Domain model handles business logic
        caseModel.update(
                command.title(),
                command.description(),
                command.goal(),
                command.acceptZakat(),
                command.documents()
        );

        caseRepository.save(caseModel);

        logger.info("Case updated successfully: {}", command.caseCode());
        return caseModel;
    }
}
