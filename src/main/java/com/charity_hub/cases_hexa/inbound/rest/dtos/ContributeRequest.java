package com.charity_hub.cases_hexa.inbound.rest.dtos;

import java.util.UUID;

/**
 * INBOUND ADAPTER - REST DTO
 */
public record ContributeRequest(
        UUID contributorId,
        Integer amount
) {
}
