package com.charity_hub.cases_hexa.core.ports.inbound;

/**
 * INBOUND PORT (Driving Port) - Hexagonal Architecture
 */
public interface DeleteDraftCaseUseCase {

    void execute(DeleteDraftCaseCommand command);

    record DeleteDraftCaseCommand(Integer caseCode) {}
}
