package com.charity_hub.cases.internal.application.services;

import com.charity_hub.cases.internal.application.contracts.ICaseReadRepo;
import com.charity_hub.cases.internal.domain.contracts.ICaseRepo;
import com.charity_hub.cases.internal.domain.model.Case.Case;
import com.charity_hub.cases.internal.domain.model.Case.CaseCode;
import com.charity_hub.cases.internal.domain.model.Case.NewCaseProbs;
import com.charity_hub.cases.internal.domain.model.Case.Status;
import com.charity_hub.cases.internal.domain.services.CaseContributionDomainService;
import com.charity_hub.shared.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * APPLICATION SERVICE - Onion Architecture
 *
 * Application Services:
 * - Orchestrate use cases and workflows
 * - Combine multiple domain operations
 * - Coordinate between domain entities and domain services
 * - Handle application-level concerns (logging, transactions)
 * - NO business logic (that's in domain models and domain services)
 *
 * This service handles ALL case-related operations (replacing individual use case handlers)
 */
@Service
public class CaseApplicationService {
    private static final Logger logger = LoggerFactory.getLogger(CaseApplicationService.class);

    private final ICaseRepo caseRepo;
    private final ICaseReadRepo caseReadRepo;
    private final CaseContributionDomainService domainService;

    public CaseApplicationService(
            ICaseRepo caseRepo,
            ICaseReadRepo caseReadRepo,
            CaseContributionDomainService domainService) {
        this.caseRepo = caseRepo;
        this.caseReadRepo = caseReadRepo;
        this.domainService = domainService;
    }

    /**
     * Create a new case
     * Combines: case creation + optional publishing
     */
    public Case createCase(String title, String description, int goal,
                           boolean publish, boolean acceptZakat, List<String> documents) {
        logger.info("Creating new case - Title: {}, Goal: {}, Publish: {}", title, goal, publish);

        var newCase = Case.newCase(
                new NewCaseProbs(
                        caseRepo.nextCaseCode(),
                        title,
                        description,
                        goal,
                        publish ? Status.OPENED : Status.DRAFT,
                        acceptZakat,
                        documents
                )
        );

        caseRepo.save(newCase);
        logger.info("Case created successfully - CaseCode: {}, Status: {}",
                newCase.getCaseCode().value(), publish ? "OPENED" : "DRAFT");

        return newCase;
    }

    /**
     * Get case by code
     */
    public Case getCase(int caseCode) {
        logger.debug("Fetching case by code: {}", caseCode);
        var case_ = caseRepo.getByCode(new CaseCode(caseCode))
                .orElseThrow(() -> new NotFoundException("Case not found: " + caseCode));

        return case_;
    }

    /**
     * Get case with funding progress
     * Combines: case retrieval + domain service calculation
     */
    public CaseWithProgress getCaseWithProgress(int caseCode) {
        logger.debug("Fetching case with progress: {}", caseCode);

        Case case_ = getCase(caseCode);

        // Use domain service for cross-entity calculation
        var progress = domainService.calculateFundingProgress(case_);

        return new CaseWithProgress(case_, progress);
    }

    /**
     * Update case details
     */
    public Case updateCase(int caseCode, String title, String description,
                           int goal, boolean acceptZakat, List<String> documentUrls) {
        logger.info("Updating case: {}", caseCode);

        var case_ = caseRepo.getByCode(new CaseCode(caseCode))
                .orElseThrow(() -> new NotFoundException("Case not found: " + caseCode));

        case_.update(title, description, goal, acceptZakat, documentUrls);
        caseRepo.save(case_);
        logger.info("Case updated successfully: {}", caseCode);
        return case_;
    }

    /**
     * Delete draft case
     */
    public void deleteDraftCase(int caseCode) {
        logger.info("Deleting draft case: {}", caseCode);

        var case_ = caseRepo.getByCode(new CaseCode(caseCode))
                .orElseThrow(() -> new NotFoundException("Case not found: " + caseCode));

        case_.delete(caseRepo);
        logger.info("Draft case deleted successfully: {}", caseCode);
    }

    /**
     * Change case status (open/close)
     * Combines: status change + auto-close check
     */
    public Case changeCaseStatus(int caseCode, String newStatus) {
        logger.info("Changing case status - CaseCode: {}, NewStatus: {}", caseCode, newStatus);

        var case_ = caseRepo.getByCode(new CaseCode(caseCode))
                .orElseThrow(() -> new NotFoundException("Case not found: " + caseCode));

        // Change status based on request
        if ("OPENED".equalsIgnoreCase(newStatus)) {
            case_.open();
        } else if ("CLOSED".equalsIgnoreCase(newStatus)) {
            case_.close();
        }

        caseRepo.save(case_);
        logger.info("Case status changed successfully: {}", caseCode);

        return case_;
    }

    /**
     * Auto-close case if funding goal reached
     * Combines: domain service check + status change
     */
    public void autoCloseCaseIfFunded(int caseCode) {
        logger.debug("Checking auto-close for case: {}", caseCode);

        var case_ = caseRepo.getByCode(new CaseCode(caseCode))
                .orElseThrow(() -> new NotFoundException("Case not found: " + caseCode));

        // Use domain service for business rule
        if (domainService.shouldAutoCloseCase(case_)) {
            logger.info("Auto-closing case {} - funding goal reached", caseCode);
            case_.close();
            caseRepo.save(case_);
        }
    }

    /**
     * Get all draft cases
     */
    public List<Case> getDraftCases() {
        logger.debug("Fetching all draft cases");
        // Implementation would use caseReadRepo
        // For now, returning empty list as placeholder
        return List.of();
    }

    /**
     * Value object combining case and progress
     */
    public record CaseWithProgress(
            Case case_,
            CaseContributionDomainService.CaseFundingProgress progress
    ) {}
}
