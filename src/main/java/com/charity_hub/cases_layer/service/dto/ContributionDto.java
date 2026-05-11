package com.charity_hub.cases_layer.service.dto;

import java.util.Date;

/**
 * Service Layer DTO - Layered Architecture
 */
public record ContributionDto(
        String id,
        String contributorId,
        Integer caseCode,
        Integer amount,
        String status,
        String paymentProof,
        Date createdAt
) {
}
