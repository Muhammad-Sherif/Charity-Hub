package com.charity_hub.cases_layer.presentation.dtos;

import java.util.UUID;

/**
 * Presentation Layer DTO - Layered Architecture
 */
public record ContributeRequest(
        UUID contributorId,
        Integer amount
) {
}
