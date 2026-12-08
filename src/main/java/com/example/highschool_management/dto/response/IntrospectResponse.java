package com.example.highschool_management.dto.response;

import lombok.Builder;

@Builder
public record IntrospectResponse(
    boolean valid
) {
}
