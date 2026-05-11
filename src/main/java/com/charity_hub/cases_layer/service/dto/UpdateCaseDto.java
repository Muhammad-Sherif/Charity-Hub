package com.charity_hub.cases_layer.service.dto;

import java.util.List;

/**
 * Service Layer Input DTO - Layered Architecture
 */
public record UpdateCaseDto(
        String title,
        String description,
        Integer goal,
        Boolean acceptZakat,
        List<String> documents
) {
}
