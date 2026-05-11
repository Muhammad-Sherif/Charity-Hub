package com.charity_hub.cases_layer.presentation.dtos;

import java.util.Date;
import java.util.List;

/**
 * Presentation Layer Response DTO - Layered Architecture
 */
public record CaseResponse(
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
