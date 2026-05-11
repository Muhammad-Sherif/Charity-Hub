package com.charity_hub.cases_hexa.core.ports.inbound;

import com.charity_hub.cases_hexa.core.model.Case;

import java.util.List;

/**
 * INBOUND PORT (Driving Port) - Hexagonal Architecture
 * Defines WHAT the application does (use case)
 * Implemented by application layer (handlers)
 * Called by inbound adapters (controllers)
 */
public interface CreateCaseUseCase {

    Case execute(CreateCaseCommand command);

    record CreateCaseCommand(
            String title,
            String description,
            Integer goal,
            Boolean publish,
            Boolean acceptZakat,
            List<String> documents
    ) {}
}
