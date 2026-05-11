package com.charity_hub.cases_hexa.inbound.rest.dtos;

import java.util.Date;
import java.util.UUID;

/**
 * INBOUND ADAPTER - REST Response DTO
 */
public record ContributionResponse(
        UUID id,
        UUID contributorId,
        Integer caseCode,
        Integer amount,
        String status,
        String paymentProof,
        Date createdAt
) {
}
