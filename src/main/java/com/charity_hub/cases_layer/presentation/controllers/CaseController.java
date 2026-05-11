package com.charity_hub.cases_layer.presentation.controllers;

import com.charity_hub.cases_layer.presentation.dtos.*;
import com.charity_hub.cases_layer.service.CaseService;
import com.charity_hub.cases_layer.service.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Presentation Layer Controller - Layered Architecture
 * Handles HTTP requests and converts between presentation DTOs and service DTOs
 * NO direct access to repository or entities
 */
@RestController
@RequestMapping("/v1/cases-layer")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> createCase(@RequestBody  CreateCaseRequest request) {
        // Convert presentation DTO to service DTO
        CreateCaseDto serviceDto = new CreateCaseDto(
                request.title(),
                request.description(),
                request.goal(),
                request.publish(),
                request.acceptZakat(),
                request.documents()
        );

        CaseDto caseDto = caseService.createCase(serviceDto);

        // Convert service DTO to presentation response
        CaseResponse response = toResponse(caseDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{caseCode}")
    public ResponseEntity<CaseResponse> getCase(@PathVariable Integer caseCode) {
        CaseDto caseDto = caseService.getCaseByCode(caseCode);
        return ResponseEntity.ok(toResponse(caseDto));
    }

    @GetMapping
    public ResponseEntity<List<CaseResponse>> getAllCases(@RequestParam(required = false) String status) {
        List<CaseDto> caseDtos = caseService.getAllCases(status);
        List<CaseResponse> responses = caseDtos.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/drafts")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<List<CaseResponse>> getDraftCases() {
        List<CaseDto> draftCases = caseService.getDraftCases();
        List<CaseResponse> responses = draftCases.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{caseCode}")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> updateCase(
            @PathVariable Integer caseCode,
            @RequestBody UpdateCaseRequest request) {
        // Convert presentation DTO to service DTO
        UpdateCaseDto serviceDto = new UpdateCaseDto(
                request.title(),
                request.description(),
                request.goal(),
                request.acceptZakat(),
                request.documents()
        );

        CaseDto updatedCase = caseService.updateCase(caseCode, serviceDto);
        return ResponseEntity.ok(toResponse(updatedCase));
    }

    @DeleteMapping("/{caseCode}")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<Void> deleteDraftCase(@PathVariable Integer caseCode) {
        caseService.deleteDraftCase(caseCode);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{caseCode}/status")
    @PreAuthorize("hasAnyAuthority('CREATE_CASES', 'FULL_ACCESS')")
    public ResponseEntity<CaseResponse> changeCaseStatus(
            @PathVariable Integer caseCode,
            @RequestBody ChangeCaseStatusRequest request) {
        CaseDto updatedCase = caseService.changeCaseStatus(caseCode, request.status());
        return ResponseEntity.ok(toResponse(updatedCase));
    }

    @PostMapping("/{caseCode}/contributions")
    public ResponseEntity<ContributionResponse> contribute(
            @PathVariable Integer caseCode,
            @RequestBody ContributeRequest request) {
        // Convert presentation DTO to service DTO
        ContributeDto serviceDto = new ContributeDto(
                request.contributorId(),
                request.amount()
        );

        ContributionDto contribution = caseService.contribute(caseCode, serviceDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(toContributionResponse(contribution));
    }

    @GetMapping("/{caseCode}/contributions")
    public ResponseEntity<List<ContributionResponse>> getCaseContributions(@PathVariable Integer caseCode) {
        List<ContributionDto> contributions = caseService.getCaseContributions(caseCode);
        List<ContributionResponse> responses = contributions.stream()
                .map(this::toContributionResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PatchMapping("/contributions/{contributionId}/pay")
    public ResponseEntity<ContributionResponse> payContribution(
            @PathVariable String contributionId,
            @RequestBody PayContributionRequest request) {
        ContributionDto contribution = caseService.payContribution(contributionId, request.paymentProof());
        return ResponseEntity.ok(toContributionResponse(contribution));
    }

    @PatchMapping("/contributions/{contributionId}/confirm")
    @PreAuthorize("hasAnyAuthority('CONFIRM_CONTRIBUTION', 'FULL_ACCESS')")
    public ResponseEntity<ContributionResponse> confirmContribution(@PathVariable String contributionId) {
        ContributionDto contribution = caseService.confirmContribution(contributionId);
        return ResponseEntity.ok(toContributionResponse(contribution));
    }

    // Presentation layer mapping methods - converts service DTOs to presentation responses
    private CaseResponse toResponse(CaseDto dto) {
        return new CaseResponse(
                dto.caseCode(),
                dto.title(),
                dto.description(),
                dto.goal(),
                dto.status(),
                dto.acceptZakat(),
                dto.documents(),
                dto.tags(),
                dto.creationDate(),
                dto.lastUpdated()
        );
    }

    private ContributionResponse toContributionResponse(ContributionDto dto) {
        return new ContributionResponse(
                dto.id(),
                dto.contributorId(),
                dto.caseCode(),
                dto.amount(),
                dto.status(),
                dto.paymentProof(),
                dto.createdAt()
        );
    }
}
