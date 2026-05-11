package com.charity_hub.cases.internal.api.dtos;

import com.charity_hub.shared.abstractions.Request;

public record ChangeCaseStatusRequest(String status) implements Request {
}
