package com.charity_hub.cases_layer.service;

import com.charity_hub.cases_layer.repository.CaseRepository;
import com.charity_hub.cases_layer.repository.entities.CaseEntity;
import com.charity_hub.cases_layer.repository.entities.ContributionEntity;
import com.charity_hub.cases_layer.service.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service Layer - Layered Architecture
 * Contains business logic and works with SERVICE DTOs only
 * NO references to presentation layer DTOs
 * Converts between service DTOs and entities internally
 */
@Service
public class CaseService {
    private static final Logger logger = LoggerFactory.getLogger(CaseService.class);

    private final CaseRepository caseRepository;

    public CaseService(CaseRepository caseRepository) {
        this.caseRepository = caseRepository;
    }

    public CaseDto createCase(CreateCaseDto dto) {
        logger.info("Creating new case - Title: {}, Goal: {}, Publish: {}",
                    dto.title(), dto.goal(), dto.publish());

        int caseCode = caseRepository.generateNextCaseCode();
        String status = dto.publish() ? "OPENED" : "DRAFT";

        CaseEntity caseEntity = new CaseEntity();
        caseEntity.setCode(caseCode);
        caseEntity.setTitle(dto.title());
        caseEntity.setDescription(dto.description());
        caseEntity.setGoal(dto.goal());
        caseEntity.setStatus(status);
        caseEntity.setAcceptZakat(dto.acceptZakat());
        caseEntity.setDocuments(dto.documents());
        caseEntity.setTags(List.of());
        caseEntity.setCreationDate(new Date());
        caseEntity.setLastUpdated(new Date());

        caseRepository.save(caseEntity);

        logger.info("Case created successfully - CaseCode: {}, Status: {}", caseCode, status);
        return entityToDto(caseEntity);
    }

    public CaseDto getCaseByCode(Integer caseCode) {
        logger.debug("Fetching case by code: {}", caseCode);
        CaseEntity entity = caseRepository.findById(caseCode)
                .orElseThrow(() -> new RuntimeException("Case not found: " + caseCode));
        return entityToDto(entity);
    }

    public List<CaseDto> getAllCases(String status) {
        logger.debug("Fetching all cases with status filter: {}", status);
        List<CaseEntity> entities;

        if (status != null && !status.isEmpty()) {
            entities = caseRepository.findByStatus(status);
        } else {
            entities = caseRepository.findAll();
        }

        return entities.stream()
                .map(this::entityToDto)
                .collect(Collectors.toList());
    }

    public List<CaseDto> getDraftCases() {
        logger.debug("Fetching draft cases");
        return caseRepository.findByStatus("DRAFT").stream()
                .map(this::entityToDto)
                .collect(Collectors.toList());
    }

    public CaseDto updateCase(Integer caseCode, UpdateCaseDto dto) {
        logger.info("Updating case: {}", caseCode);

        CaseEntity caseEntity = caseRepository.findById(caseCode)
                .orElseThrow(() -> new RuntimeException("Case not found: " + caseCode));

        caseEntity.setTitle(dto.title());
        caseEntity.setDescription(dto.description());
        caseEntity.setGoal(dto.goal());
        caseEntity.setAcceptZakat(dto.acceptZakat());
        caseEntity.setDocuments(dto.documents());
        caseEntity.setLastUpdated(new Date());

        caseRepository.save(caseEntity);

        logger.info("Case updated successfully: {}", caseCode);
        return entityToDto(caseEntity);
    }

    public void deleteDraftCase(Integer caseCode) {
        logger.info("Deleting draft case: {}", caseCode);

        CaseEntity caseEntity = caseRepository.findById(caseCode)
                .orElseThrow(() -> new RuntimeException("Case not found: " + caseCode));

        if (!"DRAFT".equals(caseEntity.getStatus())) {
            throw new RuntimeException("Cannot delete case that is not in DRAFT status");
        }

        caseRepository.delete(caseCode);
        logger.info("Draft case deleted successfully: {}", caseCode);
    }

    public CaseDto changeCaseStatus(Integer caseCode, String newStatus) {
        logger.info("Changing case status - CaseCode: {}, NewStatus: {}", caseCode, newStatus);

        CaseEntity caseEntity = caseRepository.findById(caseCode)
                .orElseThrow(() -> new RuntimeException("Case not found: " + caseCode));

        String currentStatus = caseEntity.getStatus();
        if ("OPENED".equals(newStatus) && "DRAFT".equals(currentStatus)) {
            caseEntity.setStatus("OPENED");
        } else if ("CLOSED".equals(newStatus) && "OPENED".equals(currentStatus)) {
            caseEntity.setStatus("CLOSED");
        } else {
            throw new RuntimeException("Invalid status transition from " + currentStatus + " to " + newStatus);
        }

        caseEntity.setLastUpdated(new Date());
        caseRepository.save(caseEntity);

        logger.info("Case status changed successfully: {}", caseCode);
        return entityToDto(caseEntity);
    }

    public ContributionDto contribute(Integer caseCode, ContributeDto dto) {
        logger.info("Creating contribution - CaseCode: {}, ContributorId: {}, Amount: {}",
                    caseCode, dto.contributorId(), dto.amount());

        CaseEntity caseEntity = caseRepository.findById(caseCode)
                .orElseThrow(() -> new RuntimeException("Case not found: " + caseCode));

        if (!"OPENED".equals(caseEntity.getStatus())) {
            throw new RuntimeException("Cannot contribute to case that is not OPENED");
        }

        ContributionEntity contribution = new ContributionEntity();
        contribution.setId(java.util.UUID.randomUUID().toString());
        contribution.setContributorId(dto.contributorId().toString());
        contribution.setCaseCode(caseCode);
        contribution.setAmount(dto.amount());
        contribution.setStatus("PLEDGED");
        contribution.setCreatedAt(new Date());

        caseRepository.saveContribution(contribution);

        logger.info("Contribution created successfully - ID: {}", contribution.getId());
        return contributionEntityToDto(contribution);
    }

    public ContributionDto payContribution(String contributionId, String paymentProof) {
        logger.info("Paying contribution - ID: {}", contributionId);

        ContributionEntity contribution = caseRepository.findContributionById(contributionId)
                .orElseThrow(() -> new RuntimeException("Contribution not found: " + contributionId));

        if (!"PLEDGED".equals(contribution.getStatus())) {
            throw new RuntimeException("Can only pay contributions in PLEDGED status");
        }

        contribution.setStatus("PAID");
        contribution.setPaymentProof(paymentProof);

        caseRepository.saveContribution(contribution);

        logger.info("Contribution paid successfully: {}", contributionId);
        return contributionEntityToDto(contribution);
    }

    public ContributionDto confirmContribution(String contributionId) {
        logger.info("Confirming contribution - ID: {}", contributionId);

        ContributionEntity contribution = caseRepository.findContributionById(contributionId)
                .orElseThrow(() -> new RuntimeException("Contribution not found: " + contributionId));

        if (!"PAID".equals(contribution.getStatus())) {
            throw new RuntimeException("Can only confirm contributions in PAID status");
        }

        contribution.setStatus("CONFIRMED");

        caseRepository.saveContribution(contribution);

        logger.info("Contribution confirmed successfully: {}", contributionId);
        return contributionEntityToDto(contribution);
    }

    public List<ContributionDto> getCaseContributions(Integer caseCode) {
        logger.debug("Fetching contributions for case: {}", caseCode);
        return caseRepository.findContributionsByCaseCode(caseCode).stream()
                .map(this::contributionEntityToDto)
                .collect(Collectors.toList());
    }

    // Internal mapping methods - Service layer responsibility
    private CaseDto entityToDto(CaseEntity entity) {
        return new CaseDto(
                entity.getCode(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getGoal(),
                entity.getStatus(),
                entity.getAcceptZakat(),
                entity.getDocuments(),
                entity.getTags(),
                entity.getCreationDate(),
                entity.getLastUpdated()
        );
    }

    private ContributionDto contributionEntityToDto(ContributionEntity entity) {
        return new ContributionDto(
                entity.getId(),
                entity.getContributorId(),
                entity.getCaseCode(),
                entity.getAmount(),
                entity.getStatus(),
                entity.getPaymentProof(),
                entity.getCreatedAt()
        );
    }
}
