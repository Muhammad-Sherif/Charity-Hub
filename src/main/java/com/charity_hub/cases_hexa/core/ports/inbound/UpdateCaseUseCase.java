package com.charity_hub.cases_hexa.core.ports.inbound;

import com.charity_hub.cases_hexa.core.model.Case;

import java.util.List;

/**
 * INBOUND PORT (Driving Port) - Hexagonal Architecture
 */
public interface UpdateCaseUseCase {

    Case execute(UpdateCaseCommand command);

    record UpdateCaseCommand(
            Integer caseCode,
            String title,
            String description,
            Integer goal,
            Boolean acceptZakat,
            List<String> documents
    ) {}
}
