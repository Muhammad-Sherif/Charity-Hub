package com.charity_hub.cases_layer.presentation.dtos;

import java.util.Date;

/**
 * Presentation Layer Response DTO - Layered Architecture
 */
public record ContributionResponse(
        String id,
        String contributorId,
        Integer caseCode,
        Integer amount,
        String status,
        String paymentProof,
        Date createdAt
) {
}
