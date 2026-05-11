package com.charity_hub.cases_hexa.outbound.persistence.repositories;

import com.charity_hub.cases_hexa.outbound.persistence.entities.ContributionEntity;
import com.charity_hub.cases_hexa.core.model.Contribution;
import com.charity_hub.cases_hexa.core.model.ContributionStatus;
import com.charity_hub.cases_hexa.core.ports.outbound.ContributionRepositoryPort;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * OUTBOUND ADAPTER - Repository Implementation
 * Implements OUTBOUND PORT (ContributionRepositoryPort)
 */
@Repository
public class ContributionRepositoryAdapter implements ContributionRepositoryPort {
    private static final Logger logger = LoggerFactory.getLogger(ContributionRepositoryAdapter.class);
    private static final String CONTRIBUTIONS_COLLECTION = "contributions_hexa";

    private final MongoCollection<ContributionEntity> contributionsCollection;

    public ContributionRepositoryAdapter(MongoDatabase mongoDatabase) {
        this.contributionsCollection = mongoDatabase.getCollection(CONTRIBUTIONS_COLLECTION, ContributionEntity.class);
    }

    @Override
    public void save(Contribution contribution) {
        logger.debug("Saving contribution: {}", contribution.getId());
        ContributionEntity entity = toEntity(contribution);
        contributionsCollection.replaceOne(
                Filters.eq("_id", entity.getId()),
                entity,
                new ReplaceOptions().upsert(true)
        );
        logger.info("Contribution saved: {}", contribution.getId());
    }

    @Override
    public Optional<Contribution> findById(UUID id) {
        logger.debug("Finding contribution by ID: {}", id);
        ContributionEntity entity = contributionsCollection.find(
                Filters.eq("_id", id.toString())
        ).first();

        return Optional.ofNullable(entity).map(this::toDomain);
    }

    @Override
    public List<Contribution> findByCaseCode(Integer caseCode) {
        logger.debug("Finding contributions by case code: {}", caseCode);
        return contributionsCollection.find(Filters.eq("caseCode", caseCode))
                .into(new ArrayList<>())
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    // Mapping: Domain Model → Entity
    private ContributionEntity toEntity(Contribution contribution) {
        return new ContributionEntity(
                contribution.getId().toString(),
                contribution.getContributorId().toString(),
                contribution.getCaseCode(),
                contribution.getAmount(),
                contribution.getStatus().name(),
                contribution.getPaymentProof(),
                contribution.getCreatedAt()
        );
    }

    // Mapping: Entity → Domain Model
    private Contribution toDomain(ContributionEntity entity) {
        return Contribution.reconstruct(
                UUID.fromString(entity.getId()),
                UUID.fromString(entity.getContributorId()),
                entity.getCaseCode(),
                entity.getAmount(),
                ContributionStatus.valueOf(entity.getStatus()),
                entity.getPaymentProof(),
                entity.getCreatedAt()
        );
    }
}
