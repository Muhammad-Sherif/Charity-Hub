package com.charity_hub.cases_layer.service.dto;

import java.util.Date;
import java.util.List;

/**
 * Service Layer DTO - Layered Architecture
 * Service layer works with its own DTOs, not entities or presentation DTOs
 */
public record CaseDto(
        Integer caseCode,
        String title,
        String description,
        Integer goal,
        String status,
        Boolean acceptZakat,
        List<String> documents,
        List<String> tags,
        Date creationDate,
        Date lastUpdated
) {
}
