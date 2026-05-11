package com.charity_hub.cases_hexa.core.ports.inbound;

import com.charity_hub.cases_hexa.core.model.Contribution;

import java.util.UUID;

/**
 * INBOUND PORT (Driving Port) - Hexagonal Architecture
 */
public interface ContributeUseCase {

    Contribution execute(ContributeCommand command);

    record ContributeCommand(Integer caseCode, UUID contributorId, Integer amount) {}
}
