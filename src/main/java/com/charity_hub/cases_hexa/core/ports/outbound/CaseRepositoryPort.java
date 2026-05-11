package com.charity_hub.cases_hexa.core.ports.outbound;

import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.model.CaseStatus;

import java.util.List;
import java.util.Optional;

/**
 * OUTBOUND PORT (Driven Port) - Hexagonal Architecture
 * Defines what the domain NEEDS from infrastructure
 * Implemented by outbound adapters (repository implementations)
 * Used by application layer (handlers)
 */
public interface CaseRepositoryPort {

    int generateNextCaseCode();

    void save(Case caseModel);

    Optional<Case> findById(Integer caseCode);

    List<Case> findAll();

    List<Case> findByStatus(CaseStatus status);

    void delete(Integer caseCode);
}
