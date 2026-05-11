package com.charity_hub.cases_layer.violations;

import com.charity_hub.cases_layer.presentation.dtos.CreateCaseRequest;
import com.charity_hub.cases_layer.presentation.dtos.CaseResponse;
import com.charity_hub.cases_layer.repository.CaseRepository;
import com.charity_hub.cases_layer.repository.entities.CaseEntity;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * ❌ VIOLATION EXAMPLE - DO NOT USE ❌
 *
 * This service demonstrates WRONG architecture:
 * - Service depends on Presentation layer DTOs
 * - Wrong dependency direction (Service → Presentation)
 * - Violates dependency inversion principle
 *
 * WHY THIS IS WRONG:
 * 1. Service layer depends on layer above it (Presentation)
 * 2. Dependency should flow downward, not upward
 * 3. Service is coupled to HTTP/REST concerns
 * 4. Can't reuse service from non-HTTP contexts
 * 5. Changes to presentation layer break service layer
 *
 * CORRECT DEPENDENCY: Presentation → Service → Repository
 */
@Service
public class ViolationService {

    private final CaseRepository caseRepository;

    public ViolationService(CaseRepository caseRepository) {
        this.caseRepository = caseRepository;
    }

    // ❌ WRONG: Service method uses Presentation layer DTOs as parameters
    public CaseResponse createCaseWrongWay(CreateCaseRequest request) {
        int caseCode = caseRepository.generateNextCaseCode();
        String status = request.publish() ? "OPENED" : "DRAFT";

        CaseEntity caseEntity = new CaseEntity();
        caseEntity.setCode(caseCode);
        caseEntity.setTitle(request.title());
        caseEntity.setDescription(request.description());
        caseEntity.setGoal(request.goal());
        caseEntity.setStatus(status);
        caseEntity.setAcceptZakat(request.acceptZakat());
        caseEntity.setDocuments(request.documents());
        caseEntity.setTags(List.of());
        caseEntity.setCreationDate(new Date());
        caseEntity.setLastUpdated(new Date());

        caseRepository.save(caseEntity);

        // ❌ WRONG: Service method returns Presentation layer DTO
        return new CaseResponse(
                caseEntity.getCode(),
                caseEntity.getTitle(),
                caseEntity.getDescription(),
                caseEntity.getGoal(),
                caseEntity.getStatus(),
                caseEntity.getAcceptZakat(),
                caseEntity.getDocuments(),
                caseEntity.getTags(),
                caseEntity.getCreationDate(),
                caseEntity.getLastUpdated()
        );
    }

    /**
     * PROBLEMS WITH THIS APPROACH:
     *
     * 1. WRONG DEPENDENCY DIRECTION:
     *    - Service imports from Presentation layer (CreateCaseRequest, CaseResponse)
     *    - Dependencies should flow DOWNWARD, not upward
     *    - Service layer should be BELOW presentation, not depend on it
     *
     * 2. TIGHT COUPLING TO HTTP/REST:
     *    - CreateCaseRequest is designed for HTTP requests
     *    - What if we want to call this service from:
     *      * A scheduled job?
     *      * A message queue consumer?
     *      * A command-line tool?
     *      * Another microservice?
     *    - We'd have to create HTTP DTOs in those contexts!
     *
     * 3. LAYERING VIOLATION:
     *    - Layered architecture: Presentation → Service → Data
     *    - This creates: Presentation ↔ Service (bidirectional)
     *    - Breaks the fundamental rule of layered architecture
     *
     * 4. HARD TO EVOLVE:
     *    - If presentation layer changes (e.g., GraphQL instead of REST),
     *      we have to change the service layer
     *    - Service layer should be independent of how it's called
     *
     * 5. VIOLATES SINGLE RESPONSIBILITY:
     *    - Service now knows about HTTP concerns (request/response formats)
     *    - Service should only know about business logic
     *
     * CORRECT APPROACH:
     * - Service should have its OWN DTOs (CreateCaseDto, CaseDto)
     * - Controller converts CreateCaseRequest → CreateCaseDto
     * - Service works with CreateCaseDto and returns CaseDto
     * - Controller converts CaseDto → CaseResponse
     * - Dependency flows one way: Presentation → Service → Data
     */
}
