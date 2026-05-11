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
 * Single responsibility: Get a case by code
 */
@Component
public class GetCaseUseCase {
    private static final Logger logger = LoggerFactory.getLogger(GetCaseUseCase.class);

    private final ICaseRepo caseRepo;

    public GetCaseUseCase(ICaseRepo caseRepo) {
        this.caseRepo = caseRepo;
    }

    public Case handle(GetCaseQuery query) {
        logger.debug("Fetching case by code: {}", query.caseCode());

        return caseRepo.getByCode(new CaseCode(query.caseCode()))
                .orElseThrow(() -> new NotFoundException("Case not found: " + query.caseCode()));
    }

    public record GetCaseQuery(int caseCode) {}
}
