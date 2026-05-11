package com.charity_hub.cases.internal.api.controllers;

import com.charity_hub.cases.internal.api.dtos.CreateCaseRequest;
import com.charity_hub.cases.internal.api.dtos.UpdateCaseRequest;
import com.charity_hub.cases.internal.api.dtos.ContributeRequest;
import com.charity_hub.cases.internal.api.dtos.PayContributionRequest;
import com.charity_hub.cases.internal.application.services.CaseApplicationService;
import com.charity_hub.cases.internal.application.services.ContributionApplicationService;
import com.charity_hub.cases.internal.domain.model.Case.Case;
import com.charity_hub.cases.internal.domain.model.Contribution.Contribution;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * CONTROLLER - Onion Architecture
 *
 * Controller in Onion Architecture:
 * - Calls Application Services (not individual handlers)
 * - Application Service orchestrates multiple operations
 * - Thin controller - just HTTP concerns and DTO mapping
 *
 * COMPARE WITH:
 * - Layered: Controller → Service (single service with all logic)
 * - Hexagonal: Controller → Use Case Port (one handler per use case)
 * - Onion: Controller → Application Service (combines multiple use cases)
 */
@RestController
@RequestMapping("/v1/cases-onion")
public class CaseOnionController {

    private final CaseApplicationService caseApplicationService;
    private final ContributionApplicationService contributionApplicationService;

    public CaseOnionController(
            CaseApplicationService caseApplicationService,
            ContributionApplicationService contributionApplicationService) {
        this.caseApplicationService = caseApplicationService;
        this.contributionApplicationService = contributionApplicationService;
    }

    /**
     * Create case - calls application service method
     */
    @PostMapping
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> createCase(@RequestBody CreateCaseRequest request) {
        // Call application service (which may orchestrate multiple operations)
        Case case_ = caseApplicationService.createCase(
                request.title(),
                request.description(),
                request.goal(),
                request.publish(),
                request.acceptZakat(),
                request.documents()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CaseResponse(case_.getCaseCode().value()));
    }

    /**
     * Get case - calls application service method
     */
    @GetMapping("/{caseCode}")
    public ResponseEntity<CaseResponse> getCase(@PathVariable int caseCode) {
        Case case_ = caseApplicationService.getCase(caseCode);

        return ResponseEntity.ok(new CaseResponse(case_.getCaseCode().value()));
    }

    /**
     * Get case with progress - demonstrates application service combining operations
     */
    @GetMapping("/{caseCode}/progress")
    public ResponseEntity<CaseProgressResponse> getCaseWithProgress(@PathVariable int caseCode) {
        // Application service combines case retrieval + domain service calculation
        var caseWithProgress = caseApplicationService.getCaseWithProgress(caseCode);

        return ResponseEntity.ok(new CaseProgressResponse(
                caseWithProgress.case_().getCaseCode().value(),
                caseWithProgress.case_().getTitle(),
                caseWithProgress.progress().goal(),
                caseWithProgress.progress().totalContributions(),
                caseWithProgress.progress().remainingAmount(),
                caseWithProgress.progress().percentageFunded(),
                caseWithProgress.progress().isFunded()
        ));
    }

    /**
     * Update case - calls application service method
     */
    @PutMapping("/{caseCode}")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> updateCase(
            @PathVariable int caseCode,
            @RequestBody UpdateCaseRequest request) {
        Case case_ = caseApplicationService.updateCase(
                caseCode,
                request.title(),
                request.description(),
                request.goal(),
                request.acceptZakat(),
                request.documents()
        );

        return ResponseEntity.ok(new CaseResponse(case_.getCaseCode().value()));
    }

    /**
     * Delete draft case - calls application service method
     */
    @DeleteMapping("/{caseCode}")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<Void> deleteDraftCase(@PathVariable int caseCode) {
        caseApplicationService.deleteDraftCase(caseCode);
        return ResponseEntity.noContent().build();
    }

    /**
     * Contribute - calls application service which orchestrates validation + creation
     */
    @PostMapping("/{caseCode}/contributions")
    public ResponseEntity<ContributionResponse> contribute(
            @PathVariable int caseCode,
            @RequestBody ContributeRequest request) {
        // Application service validates (via domain service) and creates contribution
        Contribution contribution = contributionApplicationService.contribute(
                caseCode,
                request.contributorId(),
                request.amount()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ContributionResponse(contribution.getId().value()));
    }

    /**
     * Pay contribution - calls application service
     */
    @PatchMapping("/contributions/{contributionId}/pay")
    public ResponseEntity<ContributionResponse> payContribution(
            @PathVariable UUID contributionId,
            @RequestBody PayContributionRequest request) {
        Contribution contribution = contributionApplicationService.payContribution(
                contributionId,
                request.paymentProof()
        );

        return ResponseEntity.ok(new ContributionResponse(contribution.getId().value()));
    }

    /**
     * Confirm contribution - demonstrates application service orchestration
     */
    @PatchMapping("/contributions/{contributionId}/confirm")
    @PreAuthorize("hasAnyAuthority('CONFIRM_CONTRIBUTION', 'FULL_ACCESS')")
    public ResponseEntity<ContributionResponse> confirmContribution(@PathVariable UUID contributionId) {
        // Application service confirms AND checks auto-close (orchestration!)
        Contribution contribution = contributionApplicationService.confirmContribution(contributionId);

        return ResponseEntity.ok(new ContributionResponse(contribution.getId().value()));
    }

    /**
     * Get contribution with case - demonstrates application service combining data
     */
    @GetMapping("/contributions/{contributionId}/with-case")
    public ResponseEntity<ContributionWithCaseResponse> getContributionWithCase(
            @PathVariable UUID contributionId) {
        // Application service combines contribution + case data
        var result = contributionApplicationService.getContributionWithCase(contributionId);

        return ResponseEntity.ok(new ContributionWithCaseResponse(
                result.contribution().getId().value(),
                result.contribution().getMoneyValue().value(),
                result.case_().getCaseCode().value(),
                result.case_().getTitle()
        ));
    }

    // Response DTOs
    record CaseResponse(int caseCode) {}

    record CaseProgressResponse(
            int caseCode,
            String title,
            int goal,
            int totalContributions,
            int remainingAmount,
            double percentageFunded,
            boolean isFunded
    ) {}

    record ContributionResponse(UUID id) {}

    record ContributionWithCaseResponse(
            UUID contributionId,
            int amount,
            int caseCode,
            String caseTitle
    ) {}
}
