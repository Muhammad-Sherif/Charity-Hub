package com.charity_hub.cases_hexa.core.ports.inbound;

import com.charity_hub.cases_hexa.core.model.Case;

import java.util.List;

/**
 * INBOUND PORT (Driving Port) - Hexagonal Architecture
 */
public interface GetAllCasesUseCase {

    List<Case> execute(GetAllCasesQuery query);

    record GetAllCasesQuery(String status) {}
}
