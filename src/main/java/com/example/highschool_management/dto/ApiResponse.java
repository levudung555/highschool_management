package com.example.highschool_management.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    @Builder.Default
    int code=1000;
    String message;
    @com.fasterxml.jackson.annotation.JsonProperty("result")
    T result;
}
