package com.charity_hub.cases_layer.presentation.dtos;

import com.google.firebase.database.annotations.NotNull;
import org.checkerframework.common.value.qual.MinLen;

import java.util.List;

/**
 * Presentation Layer DTO - Layered Architecture
 */
public record CreateCaseRequest(
        @NotNull
        String title,
        String description,
        @MinLen(100)
        Integer goal,
        Boolean publish,
        Boolean acceptZakat,
        List<String> documents
) {
}
