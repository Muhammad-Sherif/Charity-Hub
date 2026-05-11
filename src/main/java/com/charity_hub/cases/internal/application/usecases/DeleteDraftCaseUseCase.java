package com.charity_hub.cases.internal.application.usecases;

import com.charity_hub.cases.internal.domain.contracts.ICaseRepo;
import com.charity_hub.cases.internal.domain.model.Case.CaseCode;
import com.charity_hub.shared.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * USE CASE HANDLER - Hexagonal Architecture Style
 * Single responsibility: Delete a draft case
 */
@Component
public class DeleteDraftCaseUseCase {
    private static final Logger logger = LoggerFactory.getLogger(DeleteDraftCaseUseCase.class);

    private final ICaseRepo caseRepo;

    public DeleteDraftCaseUseCase(ICaseRepo caseRepo) {
        this.caseRepo = caseRepo;
    }

    public void handle(DeleteDraftCaseCommand command) {
        logger.info("Deleting draft case: {}", command.caseCode());

        var case_ = caseRepo.getByCode(new CaseCode(command.caseCode()))
                .orElseThrow(() -> new NotFoundException("Case not found: " + command.caseCode()));

        // Domain model validates business rule
        case_.delete(caseRepo);

        logger.info("Draft case deleted successfully: {}", command.caseCode());
    }

    public record DeleteDraftCaseCommand(int caseCode) {}
}
