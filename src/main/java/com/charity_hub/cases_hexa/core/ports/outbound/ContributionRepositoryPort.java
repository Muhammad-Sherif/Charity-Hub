package com.charity_hub.cases_hexa.core.ports.outbound;

import com.charity_hub.cases_hexa.core.model.Contribution;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * OUTBOUND PORT (Driven Port) - Hexagonal Architecture
 * Defines what the domain NEEDS for contribution persistence
 */
public interface ContributionRepositoryPort {

    void save(Contribution contribution);

    Optional<Contribution> findById(UUID id);

    List<Contribution> findByCaseCode(Integer caseCode);
}
