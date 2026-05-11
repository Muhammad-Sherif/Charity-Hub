package com.charity_hub.cases_hexa.inbound.rest.dtos;

import java.util.List;

/**
 * INBOUND ADAPTER - REST DTO
 */
public record UpdateCaseRequest(
        String title,
        String description,
        Integer goal,
        Boolean acceptZakat,
        List<String> documents
) {
}
