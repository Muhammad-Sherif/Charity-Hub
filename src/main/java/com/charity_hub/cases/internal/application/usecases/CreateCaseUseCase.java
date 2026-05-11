package com.charity_hub.cases.internal.application.usecases;

import com.charity_hub.cases.internal.domain.contracts.ICaseRepo;
import com.charity_hub.cases.internal.domain.model.Case.Case;
import com.charity_hub.cases.internal.domain.model.Case.NewCaseProbs;
import com.charity_hub.cases.internal.domain.model.Case.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * USE CASE HANDLER - Hexagonal Architecture Style
 * Single responsibility: Create a new case
 */
@Component
public class CreateCaseUseCase {
    private static final Logger logger = LoggerFactory.getLogger(CreateCaseUseCase.class);

    private final ICaseRepo caseRepo;

    public CreateCaseUseCase(ICaseRepo caseRepo) {
        this.caseRepo = caseRepo;
    }

    public Case handle(CreateCaseCommand command) {
        logger.info("Creating new case - Title: {}, Goal: {}, Publish: {}",
                command.title(), command.goal(), command.publish());

        var newCase = Case.newCase(
                new NewCaseProbs(
                        caseRepo.nextCaseCode(),
                        command.title(),
                        command.description(),
                        command.goal(),
                        command.publish() ? Status.OPENED : Status.DRAFT,
                        command.acceptZakat(),
                        command.documents()
                )
        );

        caseRepo.save(newCase);
        logger.info("Case created successfully - CaseCode: {}, Status: {}",
                newCase.getCaseCode().value(), command.publish() ? "OPENED" : "DRAFT");

        return newCase;
    }

    public record CreateCaseCommand(
            String title,
            String description,
            int goal,
            boolean publish,
            boolean acceptZakat,
            List<String> documents
    ) {}
}
