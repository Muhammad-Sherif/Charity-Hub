package com.charity_hub.cases_hexa.inbound.rest.dtos;

import java.util.List;

/**
 * INBOUND ADAPTER - REST DTO
 */
public record CreateCaseRequest(
        String title,
        String description,
        Integer goal,
        Boolean publish,
        Boolean acceptZakat,
        List<String> documents
) {
}
