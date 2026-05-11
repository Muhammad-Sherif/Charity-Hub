package com.charity_hub.cases_hexa.inbound.rest.dtos;

import java.util.Date;
import java.util.List;

/**
 * INBOUND ADAPTER - REST Response DTO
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
        Date lastUpdated,
        Integer totalContributions,
        Integer numberOfContributions
) {
}
