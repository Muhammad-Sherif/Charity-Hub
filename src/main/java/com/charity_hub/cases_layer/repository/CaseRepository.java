package com.charity_hub.cases_layer.repository;

import com.charity_hub.cases_layer.repository.entities.CaseEntity;
import com.charity_hub.cases_layer.repository.entities.ContributionEntity;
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

/**
 * Data Access Layer - Layered Architecture
 * Repository works directly with database entities
 */
@Repository
public class CaseRepository {
    private static final Logger logger = LoggerFactory.getLogger(CaseRepository.class);
    private static final String CASES_COLLECTION = "cases_layer";
    private static final String CONTRIBUTIONS_COLLECTION = "contributions_layer";

    private final MongoCollection<CaseEntity> casesCollection;
    private final MongoCollection<ContributionEntity> contributionsCollection;

    public CaseRepository(MongoDatabase mongoDatabase) {
        this.casesCollection = mongoDatabase.getCollection(CASES_COLLECTION, CaseEntity.class);
        this.contributionsCollection = mongoDatabase.getCollection(CONTRIBUTIONS_COLLECTION, ContributionEntity.class);
    }

    public int generateNextCaseCode() {
        CaseEntity lastCase = casesCollection.find()
                .sort(new Document("_id", -1))
                .limit(1)
                .first();
        int nextCode = (lastCase != null ? lastCase.getCode() : 30000) + 1;
        logger.debug("Generated next case code: {}", nextCode);
        return nextCode;
    }

    public void save(CaseEntity caseEntity) {
        logger.debug("Saving case entity: {}", caseEntity.getCode());
        casesCollection.replaceOne(
                Filters.eq("_id", caseEntity.getCode()),
                caseEntity,
                new ReplaceOptions().upsert(true)
        );
        logger.info("Case entity saved successfully: {}", caseEntity.getCode());
    }

    public Optional<CaseEntity> findById(Integer caseCode) {
        logger.debug("Finding case entity by code: {}", caseCode);
        CaseEntity entity = casesCollection.find(Filters.eq("_id", caseCode)).first();
        return Optional.ofNullable(entity);
    }

    public List<CaseEntity> findAll() {
        logger.debug("Finding all case entities");
        return casesCollection.find().into(new ArrayList<>());
    }

    public List<CaseEntity> findByStatus(String status) {
        logger.debug("Finding case entities by status: {}", status);
        return casesCollection.find(Filters.eq("status", status)).into(new ArrayList<>());
    }

    public void delete(Integer caseCode) {
        logger.info("Deleting case entity: {}", caseCode);
        casesCollection.deleteOne(Filters.eq("_id", caseCode));
        logger.info("Case entity deleted: {}", caseCode);
    }

    public void saveContribution(ContributionEntity contributionEntity) {
        logger.debug("Saving contribution entity: {}", contributionEntity.getId());
        contributionsCollection.replaceOne(
                Filters.eq("_id", contributionEntity.getId()),
                contributionEntity,
                new ReplaceOptions().upsert(true)
        );
        logger.info("Contribution entity saved: {}", contributionEntity.getId());
    }

    public Optional<ContributionEntity> findContributionById(String id) {
        logger.debug("Finding contribution entity by ID: {}", id);
        ContributionEntity entity = contributionsCollection.find(Filters.eq("_id", id)).first();
        return Optional.ofNullable(entity);
    }

    public List<ContributionEntity> findContributionsByCaseCode(Integer caseCode) {
        logger.debug("Finding contribution entities by case code: {}", caseCode);
        return contributionsCollection.find(Filters.eq("caseCode", caseCode)).into(new ArrayList<>());
    }
}
