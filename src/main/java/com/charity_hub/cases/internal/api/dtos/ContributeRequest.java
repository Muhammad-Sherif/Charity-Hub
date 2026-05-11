package com.charity_hub.cases.internal.api.dtos;

import com.charity_hub.shared.abstractions.Request;

import java.util.UUID;

public record ContributeRequest(UUID contributorId, int amount) implements Request {
}
