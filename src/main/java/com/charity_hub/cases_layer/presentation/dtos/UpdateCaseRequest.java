package com.charity_hub.cases_layer.presentation.dtos;

import java.util.List;

/**
 * Presentation Layer DTO - Layered Architecture
 */
public record UpdateCaseRequest(
        String title,
        String description,
        Integer goal,
        Boolean acceptZakat,
        List<String> documents
) {
}
