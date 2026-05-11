package com.charity_hub.cases_hexa.core.handlers;

import com.charity_hub.cases_hexa.core.exceptions.CaseNotFoundException;
import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.ports.inbound.ChangeCaseStatusUseCase;
import com.charity_hub.cases_hexa.core.ports.outbound.CaseRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * APPLICATION LAYER - Hexagonal Architecture
 */
@Component
public class ChangeCaseStatusHandler implements ChangeCaseStatusUseCase {
    private static final Logger logger = LoggerFactory.getLogger(ChangeCaseStatusHandler.class);

    private final CaseRepositoryPort caseRepository;

    public ChangeCaseStatusHandler(CaseRepositoryPort caseRepository) {
        this.caseRepository = caseRepository;
    }

    @Override
    public Case execute(ChangeCaseStatusCommand command) {
        logger.info("Changing case status - CaseCode: {}, NewStatus: {}",
                command.caseCode(), command.status());

        Case caseModel = caseRepository.findById(command.caseCode())
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + command.caseCode()));

         caseModel.open();


        caseRepository.save(caseModel);

        logger.info("Case status changed successfully: {}", command.caseCode());
        return caseModel;
    }
}
