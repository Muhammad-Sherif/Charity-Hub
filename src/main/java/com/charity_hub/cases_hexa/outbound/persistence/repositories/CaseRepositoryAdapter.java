package com.charity_hub.cases_hexa.outbound.persistence.repositories;

import com.charity_hub.cases_hexa.outbound.persistence.entities.CaseEntity;
import com.charity_hub.cases_hexa.outbound.persistence.entities.ContributionEntity;
import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.model.CaseStatus;
import com.charity_hub.cases_hexa.core.model.Contribution;
import com.charity_hub.cases_hexa.core.model.ContributionStatus;
import com.charity_hub.cases_hexa.core.ports.outbound.CaseRepositoryPort;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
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
 * Implements OUTBOUND PORT (CaseRepositoryPort)
 * Handles persistence and mapping between domain and database
 */
@Repository
public class CaseRepositoryAdapter implements CaseRepositoryPort {
    private static final Logger logger = LoggerFactory.getLogger(CaseRepositoryAdapter.class);
    private static final String CASES_COLLECTION = "cases_hexa";
    private static final String CONTRIBUTIONS_COLLECTION = "contributions_hexa";

    private final MongoCollection<CaseEntity> casesCollection;
    private final MongoCollection<ContributionEntity> contributionsCollection;

    public CaseRepositoryAdapter(MongoDatabase mongoDatabase) {
        this.casesCollection = mongoDatabase.getCollection(CASES_COLLECTION, CaseEntity.class);
        this.contributionsCollection = mongoDatabase.getCollection(CONTRIBUTIONS_COLLECTION, ContributionEntity.class);
    }

    @Override
    public int generateNextCaseCode() {
        CaseEntity lastCase = casesCollection.find()
                .sort(new Document("_id", -1))
                .limit(1)
                .first();
        int nextCode = (lastCase != null ? lastCase.getCode() : 40000) + 1;
        logger.debug("Generated next case code: {}", nextCode);
        return nextCode;
    }

    @Override
    public void save(Case caseModel) {
        logger.debug("Saving case: {}", caseModel.getCaseCode());
        CaseEntity entity = toEntity(caseModel);
        casesCollection.replaceOne(
                Filters.eq("_id", entity.getCode()),
                entity,
                new ReplaceOptions().upsert(true)
        );
        logger.info("Case saved successfully: {}", caseModel.getCaseCode());
    }

    @Override
    public Optional<Case> findById(Integer caseCode) {
        logger.debug("Finding case by code: {}", caseCode);
        CaseEntity entity = casesCollection.find(Filters.eq("_id", caseCode)).first();

        if (entity == null) {
            logger.debug("Case not found: {}", caseCode);
            return Optional.empty();
        }

        // Fetch contributions for this case
        List<Contribution> contributions = findContributionsByCaseCode(caseCode);

        return Optional.of(toDomain(entity, contributions));
    }

    @Override
    public List<Case> findAll() {
        logger.debug("Finding all cases");
        return casesCollection.find()
                .into(new ArrayList<>())
                .stream()
                .map(entity -> {
                    List<Contribution> contributions = findContributionsByCaseCode(entity.getCode());
                    return toDomain(entity, contributions);
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<Case> findByStatus(CaseStatus status) {
        logger.debug("Finding cases by status: {}", status);
        return casesCollection.find(Filters.eq("status", status.name()))
                .into(new ArrayList<>())
                .stream()
                .map(entity -> {
                    List<Contribution> contributions = findContributionsByCaseCode(entity.getCode());
                    return toDomain(entity, contributions);
                })
                .collect(Collectors.toList());
    }

    @Override
    public void delete(Integer caseCode) {
        logger.info("Deleting case: {}", caseCode);
        casesCollection.deleteOne(Filters.eq("_id", caseCode));
        logger.info("Case deleted: {}", caseCode);
    }

    private List<Contribution> findContributionsByCaseCode(Integer caseCode) {
        return contributionsCollection.find(Filters.eq("caseCode", caseCode))
                .into(new ArrayList<>())
                .stream()
                .map(this::contributionToDomain)
                .collect(Collectors.toList());
    }

    // Mapping: Domain Model → Entity
    private CaseEntity toEntity(Case caseModel) {
        return new CaseEntity(
                caseModel.getCaseCode(),
                caseModel.getTitle(),
                caseModel.getDescription(),
                caseModel.getGoal(),
                caseModel.getStatus().name(),
                caseModel.getAcceptZakat(),
                caseModel.getDocuments(),
                caseModel.getTags(),
                caseModel.getCreationDate(),
                caseModel.getLastUpdated()
        );
    }

    // Mapping: Entity → Domain Model
    private Case toDomain(CaseEntity entity, List<Contribution> contributions) {
        return Case.reconstruct(
                entity.getCode(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getGoal(),
                CaseStatus.valueOf(entity.getStatus()),
                entity.getAcceptZakat(),
                entity.getDocuments(),
                entity.getTags(),
                entity.getCreationDate(),
                entity.getLastUpdated(),
                contributions
        );
    }

    private Contribution contributionToDomain(ContributionEntity entity) {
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
