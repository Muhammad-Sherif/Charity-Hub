package com.charity_hub.cases.internal.application.usecases;

import com.charity_hub.cases.internal.domain.contracts.ICaseRepo;
import com.charity_hub.cases.internal.domain.model.Case.Case;
import com.charity_hub.cases.internal.domain.model.Case.CaseCode;
import com.charity_hub.shared.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * USE CASE HANDLER - Hexagonal Architecture Style
 * Single responsibility: Change case status
 */
@Component
public class ChangeCaseStatusUseCase {
    private static final Logger logger = LoggerFactory.getLogger(ChangeCaseStatusUseCase.class);

    private final ICaseRepo caseRepo;

    public ChangeCaseStatusUseCase(ICaseRepo caseRepo) {
        this.caseRepo = caseRepo;
    }

    public Case handle(ChangeCaseStatusCommand command) {
        logger.info("Changing case status - CaseCode: {}, NewStatus: {}",
                command.caseCode(), command.status());

        var case_ = caseRepo.getByCode(new CaseCode(command.caseCode()))
                .orElseThrow(() -> new NotFoundException("Case not found: " + command.caseCode()));

        // Domain model handles status transition logic
        if ("OPENED".equalsIgnoreCase(command.status())) {
            case_.open();
        } else if ("CLOSED".equalsIgnoreCase(command.status())) {
            case_.close();
        }

        caseRepo.save(case_);
        logger.info("Case status changed successfully: {}", command.caseCode());

        return case_;
    }

    public record ChangeCaseStatusCommand(int caseCode, String status) {}
}
