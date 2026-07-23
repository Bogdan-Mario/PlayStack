package com.team4.api.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Forma standard a unui raspuns de eroare, conforma cu schema `Error` din openapi.yaml.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String code, String message, List<FieldIssue> details) {

    public record FieldIssue(String field, String issue) {
    }

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, null);
    }
}
