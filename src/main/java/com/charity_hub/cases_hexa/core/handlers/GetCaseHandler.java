package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.exceptions.CaseNotFoundException;
import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.ports.inbound.GetCaseUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.CaseRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 */
@Component
public class GetCaseHandler implements GetCaseUseCase {
    private static final Logger logger = LoggerFactory.getLogger(GetCaseHandler.class);

    private final CaseRepositoryPort caseRepository;

    public GetCaseHandler(CaseRepositoryPort caseRepository) {
        this.caseRepository = caseRepository;
    }

    @Override
    public Case execute(GetCaseQuery query) {
        logger.debug("Fetching case by code: {}", query.caseCode());
        return caseRepository.findById(query.caseCode())
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + query.caseCode()));
    }
}
