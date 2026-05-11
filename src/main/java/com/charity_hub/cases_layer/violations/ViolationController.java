package com.charity_hub.cases_layer.violations;

import com.charity_hub.cases_layer.presentation.dtos.CreateCaseRequest;
import com.charity_hub.cases_layer.repository.CaseRepository;
import com.charity_hub.cases_layer.repository.entities.CaseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.List;

/**
 * ❌ VIOLATION EXAMPLE - DO NOT USE ❌
 *
 * This controller demonstrates WRONG architecture:
 * - Controller directly accesses Repository (skips Service layer)
 * - Business logic is in the Presentation layer
 * - Violates separation of concerns
 *
 * WHY THIS IS WRONG:
 * 1. Bypasses service layer - no single place for business logic
 * 2. Business logic scattered in multiple controllers
 * 3. Hard to test business rules
 * 4. Hard to reuse logic from other entry points
 * 5. Breaks layered architecture principle
 *
 * CORRECT FLOW: Controller → Service → Repository
 */
@RestController
public class ViolationController {

    // ❌ WRONG: Controller should NOT have direct access to Repository
    private final CaseRepository caseRepository;

    public ViolationController(CaseRepository caseRepository) {
        this.caseRepository = caseRepository;
    }

    @PostMapping("/v1/cases-layer/violation/create")
    public CaseEntity createCaseWrongWay(@RequestBody CreateCaseRequest request) {
        // ❌ WRONG: Business logic in controller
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

        // ❌ WRONG: Direct repository call from controller
        caseRepository.save(caseEntity);

        // ❌ WRONG: Returning entity to presentation layer
        return caseEntity;
    }

    /**
     * PROBLEMS WITH THIS APPROACH:
     *
     * 1. LAYER VIOLATION:
     *    - Presentation layer (Controller) directly calling Data layer (Repository)
     *    - Skips Service layer entirely
     *
     * 2. BUSINESS LOGIC IN WRONG PLACE:
     *    - Logic like "if publish then OPENED else DRAFT" is in controller
     *    - What if we add another controller? Duplicate this logic?
     *
     * 3. HARD TO TEST:
     *    - Can't test business logic without HTTP framework
     *    - Need to mock HTTP request/response
     *
     * 4. HARD TO REUSE:
     *    - What if we want to create cases from a batch job?
     *    - What if we want to create cases from a message queue?
     *    - We'd have to duplicate all this logic
     *
     * 5. TIGHT COUPLING:
     *    - Controller is tightly coupled to database entities
     *    - Hard to change database without changing controller
     *
     * CORRECT APPROACH:
     * - Controller should only handle HTTP concerns (request/response)
     * - Call CaseService.createCase() instead
     * - Service layer handles all business logic
     * - Repository handles only data access
     */
}
