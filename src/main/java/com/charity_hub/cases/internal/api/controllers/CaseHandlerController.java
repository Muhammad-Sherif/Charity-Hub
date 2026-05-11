package com.charity_hub.cases.internal.api.controllers;

import com.charity_hub.cases.internal.api.dtos.*;
import com.charity_hub.cases.internal.application.usecases.*;
import com.charity_hub.cases.internal.domain.model.Case.Case;
import com.charity_hub.cases.internal.domain.model.Contribution.Contribution;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * CONTROLLER - Hexagonal Architecture Style (v2)
 *
 * This controller demonstrates Hexagonal Architecture approach:
 * - Each endpoint calls a SINGLE focused handler
 * - One handler per use case
 * - Handlers are independent and focused
 *
 * COMPARE WITH v1 (/v1/cases-onion):
 * - v1: Controller → Application Service (combines multiple use cases)
 * - v2: Controller → Individual UseCase (one use case per handler)
 */
@RestController
@RequestMapping("/v2/cases")
public class CaseHandlerController {

    private final CreateCaseUseCase createCaseUseCase;
    private final GetCaseUseCase getCaseUseCase;
    private final UpdateCaseUseCase updateCaseUseCase;
    private final DeleteDraftCaseUseCase deleteDraftCaseUseCase;
    private final ChangeCaseStatusUseCase changeCaseStatusUseCase;
    private final ContributeUseCase contributeUseCase;
    private final PayContributionUseCase payContributionUseCase;
    private final ConfirmContributionUseCase confirmContributionUseCase;

    public CaseHandlerController(
            CreateCaseUseCase createCaseUseCase,
            GetCaseUseCase getCaseUseCase,
            UpdateCaseUseCase updateCaseUseCase,
            DeleteDraftCaseUseCase deleteDraftCaseUseCase,
            ChangeCaseStatusUseCase changeCaseStatusUseCase,
            ContributeUseCase contributeUseCase,
            PayContributionUseCase payContributionUseCase,
            ConfirmContributionUseCase confirmContributionUseCase) {
        this.createCaseUseCase = createCaseUseCase;
        this.getCaseUseCase = getCaseUseCase;
        this.updateCaseUseCase = updateCaseUseCase;
        this.deleteDraftCaseUseCase = deleteDraftCaseUseCase;
        this.changeCaseStatusUseCase = changeCaseStatusUseCase;
        this.contributeUseCase = contributeUseCase;
        this.payContributionUseCase = payContributionUseCase;
        this.confirmContributionUseCase = confirmContributionUseCase;
    }

    /**
     * Create case - calls single focused handler
     */
    @PostMapping
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> createCase(@RequestBody CreateCaseRequest request) {
        // Map DTO to command
        var command = new CreateCaseUseCase.CreateCaseCommand(
                request.title(),
                request.description(),
                request.goal(),
                request.publish(),
                request.acceptZakat(),
                request.documents()
        );

        // Call single handler
        Case case_ = createCaseUseCase.handle(command);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CaseResponse(case_.getCaseCode().value()));
    }

    /**
     * Get case - calls single focused handler
     */
    @GetMapping("/{caseCode}")
    public ResponseEntity<CaseResponse> getCase(@PathVariable int caseCode) {
        var query = new GetCaseUseCase.GetCaseQuery(caseCode);

        Case case_ = getCaseUseCase.handle(query);

        return ResponseEntity.ok(new CaseResponse(case_.getCaseCode().value()));
    }

    /**
     * Update case - calls single focused handler
     */
    @PutMapping("/{caseCode}")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> updateCase(
            @PathVariable int caseCode,
            @RequestBody UpdateCaseRequest request) {
        var command = new UpdateCaseUseCase.UpdateCaseCommand(
                caseCode,
                request.title(),
                request.description(),
                request.goal(),
                request.acceptZakat(),
                request.documents()
        );

        Case case_ = updateCaseUseCase.handle(command);

        return ResponseEntity.ok(new CaseResponse(case_.getCaseCode().value()));
    }

    /**
     * Delete draft case - calls single focused handler
     */
    @DeleteMapping("/{caseCode}")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<Void> deleteDraftCase(@PathVariable int caseCode) {
        var command = new DeleteDraftCaseUseCase.DeleteDraftCaseCommand(caseCode);

        deleteDraftCaseUseCase.handle(command);

        return ResponseEntity.noContent().build();
    }

    /**
     * Change case status - calls single focused handler
     */
    @PatchMapping("/{caseCode}/status")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> changeCaseStatus(
            @PathVariable int caseCode,
            @RequestBody ChangeCaseStatusRequest request) {
        var command = new ChangeCaseStatusUseCase.ChangeCaseStatusCommand(
                caseCode,
                request.status()
        );

        Case case_ = changeCaseStatusUseCase.handle(command);

        return ResponseEntity.ok(new CaseResponse(case_.getCaseCode().value()));
    }

    /**
     * Contribute - calls single focused handler
     */
    @PostMapping("/{caseCode}/contributions")
    public ResponseEntity<ContributionResponse> contribute(
            @PathVariable int caseCode,
            @RequestBody ContributeRequest request) {
        var command = new ContributeUseCase.ContributeCommand(
                caseCode,
                request.contributorId(),
                request.amount()
        );

        Contribution contribution = contributeUseCase.handle(command);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ContributionResponse(contribution.getId().value()));
    }

    /**
     * Pay contribution - calls single focused handler
     */
    @PatchMapping("/contributions/{contributionId}/pay")
    public ResponseEntity<ContributionResponse> payContribution(
            @PathVariable UUID contributionId,
            @RequestBody PayContributionRequest request) {
        var command = new PayContributionUseCase.PayContributionCommand(
                contributionId,
                request.paymentProof()
        );

        Contribution contribution = payContributionUseCase.handle(command);

        return ResponseEntity.ok(new ContributionResponse(contribution.getId().value()));
    }

    /**
     * Confirm contribution - calls single focused handler
     */
    @PatchMapping("/contributions/{contributionId}/confirm")
    @PreAuthorize("hasAnyAuthority('CONFIRM_CONTRIBUTION', 'FULL_ACCESS')")
    public ResponseEntity<ContributionResponse> confirmContribution(@PathVariable UUID contributionId) {
        var command = new ConfirmContributionUseCase.ConfirmContributionCommand(contributionId);

        Contribution contribution = confirmContributionUseCase.handle(command);

        return ResponseEntity.ok(new ContributionResponse(contribution.getId().value()));
    }

    // Response DTOs
    record CaseResponse(int caseCode) {}
    record ContributionResponse(UUID id) {}
}
