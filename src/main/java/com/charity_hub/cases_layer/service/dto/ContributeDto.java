package com.charity_hub.cases_layer.service.dto;

import java.util.UUID;

/**
 * Service Layer Input DTO - Layered Architecture
 */
public record ContributeDto(
        UUID contributorId,
        Integer amount
) {
}
