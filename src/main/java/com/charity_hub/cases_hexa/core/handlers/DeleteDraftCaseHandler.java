package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.exceptions.CaseNotFoundException;
import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.ports.inbound.DeleteDraftCaseUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.CaseRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 */
@Component
public class DeleteDraftCaseHandler implements DeleteDraftCaseUseCase {
    private static final Logger logger = LoggerFactory.getLogger(DeleteDraftCaseHandler.class);

    private final CaseRepositoryPort caseRepository;

    public DeleteDraftCaseHandler(CaseRepositoryPort caseRepository) {
        this.caseRepository = caseRepository;
    }

    @Override
    public void execute(DeleteDraftCaseCommand command) {
        logger.info("Deleting draft case: {}", command.caseCode());

        Case caseModel = caseRepository.findById(command.caseCode())
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + command.caseCode()));

        // Domain model validates business rule
        caseModel.delete();

        caseRepository.delete(command.caseCode());

        logger.info("Draft case deleted successfully: {}", command.caseCode());
    }
}
