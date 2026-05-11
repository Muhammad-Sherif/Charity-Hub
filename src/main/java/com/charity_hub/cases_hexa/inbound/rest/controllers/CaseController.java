package com.charity_hub.cases_hexa.inbound.rest.controllers;

import com.charity_hub.cases_hexa.inbound.rest.dtos.*;
import com.charity_hub.cases_hexa.core.model.Case;
import com.charity_hub.cases_hexa.core.model.Contribution;
import com.charity_hub.cases_hexa.core.ports.inbound.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * INBOUND ADAPTER - REST Controller (Hexagonal Architecture)
 * Calls INBOUND PORTS (use cases)
 * Converts between REST DTOs and domain commands/queries
 * NO business logic - only HTTP handling and DTO mapping
 */
@RestController
@RequestMapping("/v1/cases-hexa")
public class CaseController {

    private final CreateCaseUseCase createCaseUseCase;
    private final GetCaseUseCase getCaseUseCase;
    private final GetAllCasesUseCase getAllCasesUseCase;
    private final UpdateCaseUseCase updateCaseUseCase;
    private final DeleteDraftCaseUseCase deleteDraftCaseUseCase;
    private final ChangeCaseStatusUseCase changeCaseStatusUseCase;
    private final ContributeUseCase contributeUseCase;
    private final PayContributionUseCase payContributionUseCase;
    private final ConfirmContributionUseCase confirmContributionUseCase;

    public CaseController(CreateCaseUseCase createCaseUseCase,
                          GetCaseUseCase getCaseUseCase,
                          GetAllCasesUseCase getAllCasesUseCase,
                          UpdateCaseUseCase updateCaseUseCase,
                          DeleteDraftCaseUseCase deleteDraftCaseUseCase,
                          ChangeCaseStatusUseCase changeCaseStatusUseCase,
                          ContributeUseCase contributeUseCase,
                          PayContributionUseCase payContributionUseCase,
                          ConfirmContributionUseCase confirmContributionUseCase) {
        this.createCaseUseCase = createCaseUseCase;
        this.getCaseUseCase = getCaseUseCase;
        this.getAllCasesUseCase = getAllCasesUseCase;
        this.updateCaseUseCase = updateCaseUseCase;
        this.deleteDraftCaseUseCase = deleteDraftCaseUseCase;
        this.changeCaseStatusUseCase = changeCaseStatusUseCase;
        this.contributeUseCase = contributeUseCase;
        this.payContributionUseCase = payContributionUseCase;
        this.confirmContributionUseCase = confirmContributionUseCase;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> createCase(@RequestBody CreateCaseRequest request) {
        // Convert REST DTO to domain command
        var command = new CreateCaseUseCase.CreateCaseCommand(
                request.title(),
                request.description(),
                request.goal(),
                request.publish(),
                request.acceptZakat(),
                request.documents()
        );

        // Call use case (inbound port)
        Case caseModel = createCaseUseCase.execute(command);

        // Convert domain model to REST response
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(caseModel));
    }

    @GetMapping("/{caseCode}")
    public ResponseEntity<CaseResponse> getCase(@PathVariable Integer caseCode) {
        var query = new GetCaseUseCase.GetCaseQuery(caseCode);
        Case caseModel = getCaseUseCase.execute(query);
        return ResponseEntity.ok(toResponse(caseModel));
    }

    @GetMapping
    public ResponseEntity<List<CaseResponse>> getAllCases(@RequestParam(required = false) String status) {
        var query = new GetAllCasesUseCase.GetAllCasesQuery(status);
        List<Case> cases = getAllCasesUseCase.execute(query);
        List<CaseResponse> responses = cases.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{caseCode}")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> updateCase(
            @PathVariable Integer caseCode,
            @RequestBody UpdateCaseRequest request) {
        var command = new UpdateCaseUseCase.UpdateCaseCommand(
                caseCode,
                request.title(),
                request.description(),
                request.goal(),
                request.acceptZakat(),
                request.documents()
        );

        Case updatedCase = updateCaseUseCase.execute(command);
        return ResponseEntity.ok(toResponse(updatedCase));
    }

    @DeleteMapping("/{caseCode}")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<Void> deleteDraftCase(@PathVariable Integer caseCode) {
        var command = new DeleteDraftCaseUseCase.DeleteDraftCaseCommand(caseCode);
        deleteDraftCaseUseCase.execute(command);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{caseCode}/status")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> changeCaseStatus(
            @PathVariable Integer caseCode,
            @RequestBody ChangeCaseStatusRequest request) {
        var command = new ChangeCaseStatusUseCase.ChangeCaseStatusCommand(caseCode, request.status());
        Case updatedCase = changeCaseStatusUseCase.execute(command);
        return ResponseEntity.ok(toResponse(updatedCase));
    }

    @PostMapping("/{caseCode}/contributions")
    public ResponseEntity<ContributionResponse> contribute(
            @PathVariable Integer caseCode,
            @RequestBody ContributeRequest request) {
        var command = new ContributeUseCase.ContributeCommand(
                caseCode,
                request.contributorId(),
                request.amount()
        );

        Contribution contribution = contributeUseCase.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(toContributionResponse(contribution));
    }

    @PatchMapping("/contributions/{contributionId}/pay")
    public ResponseEntity<ContributionResponse> payContribution(
            @PathVariable String contributionId,
            @RequestBody PayContributionRequest request) {
        var command = new PayContributionUseCase.PayContributionCommand(
                contributionId,
                request.paymentProof()
        );

        Contribution contribution = payContributionUseCase.execute(command);
        return ResponseEntity.ok(toContributionResponse(contribution));
    }

    @PatchMapping("/contributions/{contributionId}/confirm")
    @PreAuthorize("hasAnyAuthority('CONFIRM_CONTRIBUTION', 'FULL_ACCESS')")
    public ResponseEntity<ContributionResponse> confirmContribution(@PathVariable String contributionId) {
        var command = new ConfirmContributionUseCase.ConfirmContributionCommand(contributionId);
        Contribution contribution = confirmContributionUseCase.execute(command);
        return ResponseEntity.ok(toContributionResponse(contribution));
    }

    // Adapter mapping methods - converts domain models to REST responses
    private CaseResponse toResponse(Case caseModel) {
        return new CaseResponse(
                caseModel.getCaseCode(),
                caseModel.getTitle(),
                caseModel.getDescription(),
                caseModel.getGoal(),
                caseModel.getStatus().name(),
                caseModel.getAcceptZakat(),
                caseModel.getDocuments(),
                caseModel.getTags(),
                caseModel.getCreationDate(),
                caseModel.getLastUpdated(),
                caseModel.getTotalContributions(),
                caseModel.getNumberOfContributions()
        );
    }

    private ContributionResponse toContributionResponse(Contribution contribution) {
        return new ContributionResponse(
                contribution.getId(),
                contribution.getContributorId(),
                contribution.getCaseCode(),
                contribution.getAmount(),
                contribution.getStatus().name(),
                contribution.getPaymentProof(),
                contribution.getCreatedAt()
        );
    }
}
