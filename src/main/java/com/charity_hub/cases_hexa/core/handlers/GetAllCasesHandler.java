package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.model.CaseStatus;
import com.charity_hub.cases_hexa.core.ports.inbound.GetAllCasesUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.CaseRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 */
@Component
public class GetAllCasesHandler implements GetAllCasesUseCase {
    private static final Logger logger = LoggerFactory.getLogger(GetAllCasesHandler.class);

    private final CaseRepositoryPort caseRepository;

    public GetAllCasesHandler(CaseRepositoryPort caseRepository) {
        this.caseRepository = caseRepository;
    }

    @Override
    public List<Case> execute(GetAllCasesQuery query) {
        logger.debug("Fetching all cases with status filter: {}", query.status());

        if (query.status() != null && !query.status().isEmpty()) {
            CaseStatus status = CaseStatus.valueOf(query.status());
            return caseRepository.findByStatus(status);
        }

        return caseRepository.findAll();
    }
}
