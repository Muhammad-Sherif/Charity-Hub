package com.charity_hub.cases_hexa.core.ports.inbound;

import com.charity_hub.cases_hexa.core.model.Case;

/**
 * INBOUND PORT (Driving Port) - Hexagonal Architecture
 */
public interface ChangeCaseStatusUseCase {

    Case execute(ChangeCaseStatusCommand command);

    record ChangeCaseStatusCommand(Integer caseCode, String status) {}
}
