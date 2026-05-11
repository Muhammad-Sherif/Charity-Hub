package com.charity_hub.cases.internal.application.services;

import com.charity_hub.cases.internal.domain.contracts.ICaseRepo;
import com.charity_hub.cases.internal.domain.model.Case.Case;
import com.charity_hub.cases.internal.domain.model.Case.CaseCode;
import com.charity_hub.cases.internal.domain.model.Contribution.Contribution;
import com.charity_hub.cases.internal.domain.services.CaseContributionDomainService;
import com.charity_hub.shared.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * APPLICATION SERVICE - Onion Architecture
 *
 * Handles ALL contribution-related operations
 * Orchestrates workflows involving contributions and cases
 */
@Service
public class ContributionApplicationService {
    private static final Logger logger = LoggerFactory.getLogger(ContributionApplicationService.class);

    private final ICaseRepo caseRepo;
    private final CaseContributionDomainService domainService;
    private final CaseApplicationService caseApplicationService;

    public ContributionApplicationService(
            ICaseRepo caseRepo,
            CaseContributionDomainService domainService,
            CaseApplicationService caseApplicationService) {
        this.caseRepo = caseRepo;
        this.domainService = domainService;
        this.caseApplicationService = caseApplicationService;
    }

    /**
     * Create contribution
     * Combines: validation + contribution creation + auto-close check
     */
    public Contribution contribute(int caseCode, UUID contributorId, int amount) {
        logger.info("Creating contribution - CaseCode: {}, ContributorId: {}, Amount: {}",
                caseCode, contributorId, amount);

        var case_ = caseRepo.getByCode(new CaseCode(caseCode))
                .orElseThrow(() -> new NotFoundException("Case not found: " + caseCode));

        // Use domain service for cross-entity validation
        domainService.validateContributionAmount(case_, amount);

        // Domain model handles contribution creation
        var contribution = case_.contribute(contributorId, amount);

        caseRepo.save(case_);
        logger.info("Contribution created successfully - ID: {}", contribution.getId());

        return contribution;
    }

    /**
     * Pay contribution
     * Combines: payment + auto-close check
     */
    public Contribution payContribution(UUID contributionId, String paymentProof) {
        logger.info("Paying contribution - ID: {}, PaymentProof provided: {}",
                contributionId, paymentProof != null);

        var contribution = caseRepo.getContributionById(contributionId)
                .orElseThrow(() -> new NotFoundException("Contribution not found: " + contributionId));

        contribution.pay(paymentProof);
        caseRepo.save(contribution);

        logger.info("Contribution paid successfully: {}", contributionId);
        return contribution;
    }

    /**
     * Confirm contribution
     * Combines: confirmation + auto-close check
     */
    public Contribution confirmContribution(UUID contributionId) {
        logger.info("Confirming contribution - ID: {}", contributionId);

        var contribution = caseRepo.getContributionById(contributionId)
                .orElseThrow(() -> new NotFoundException("Contribution not found: " + contributionId));

        contribution.confirm();
        caseRepo.save(contribution);

        // After confirmation, check if case should be auto-closed
        // This demonstrates application service orchestration
        caseApplicationService.autoCloseCaseIfFunded(contribution.getCaseId().value());

        logger.info("Contribution confirmed successfully: {}", contributionId);
        return contribution;
    }

    /**
     * Get contribution with case context
     * Combines: contribution retrieval + case details
     */
    public ContributionWithCase getContributionWithCase(UUID contributionId) {
        logger.debug("Fetching contribution with case context: {}", contributionId);

        var contribution = caseRepo.getContributionById(contributionId)
                .orElseThrow(() -> new NotFoundException("Contribution not found: " + contributionId));

        var case_ = caseRepo.getByCode(contribution.getCaseId())
                .orElseThrow(() -> new NotFoundException("Case not found: " + contribution.getCaseId()));

        return new ContributionWithCase(contribution, case_);
    }

    /**
     * Value object combining contribution and case
     */
    public record ContributionWithCase(
            Contribution contribution,
            Case case_
    ) {}
}
