package com.example.highschool_management.dto.request;

import lombok.Builder;

@Builder
public record IntrospectRequest(String token) {
}
