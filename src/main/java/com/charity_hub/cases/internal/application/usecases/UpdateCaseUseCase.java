package com.charity_hub.cases.internal.application.usecases;

import com.charity_hub.cases.internal.domain.contracts.ICaseRepo;
import com.charity_hub.cases.internal.domain.model.Case.Case;
import com.charity_hub.cases.internal.domain.model.Case.CaseCode;
import com.charity_hub.shared.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * USE CASE HANDLER - Hexagonal Architecture Style
 * Single responsibility: Update case details
 */
@Component
public class UpdateCaseUseCase {
    private static final Logger logger = LoggerFactory.getLogger(UpdateCaseUseCase.class);

    private final ICaseRepo caseRepo;

    public UpdateCaseUseCase(ICaseRepo caseRepo) {
        this.caseRepo = caseRepo;
    }

    public Case handle(UpdateCaseCommand command) {
        logger.info("Updating case: {}", command.caseCode());

        var case_ = caseRepo.getByCode(new CaseCode(command.caseCode()))
                .orElseThrow(() -> new NotFoundException("Case not found: " + command.caseCode()));

        case_.update(
                command.title(),
                command.description(),
                command.goal(),
                command.acceptZakat(),
                command.documents()
        );

        caseRepo.save(case_);
        logger.info("Case updated successfully: {}", command.caseCode());

        return case_;
    }

    public record UpdateCaseCommand(
            int caseCode,
            String title,
            String description,
            int goal,
            boolean acceptZakat,
            List<String> documents
    ) {}
}
