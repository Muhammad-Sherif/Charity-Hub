package com.charity_hub.cases_hexa.core.ports.inbound;

import com.charity_hub.cases_hexa.core.model.Case;

/**
 * INBOUND PORT (Driving Port) - Hexagonal Architecture
 */
public interface GetCaseUseCase {

    Case execute(GetCaseQuery query);

    record GetCaseQuery(Integer caseCode) {}
}
