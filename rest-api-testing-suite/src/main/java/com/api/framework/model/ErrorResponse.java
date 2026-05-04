package com.api.framework.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * Standard error envelope returned by most REST APIs.
 * Fields are optional to accommodate different error schemas.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ErrorResponse {

    private String       code;
    private String       message;
    private String       traceId;
    private List<FieldError> errors;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FieldError {
        private String field;
        private String issue;
        private Object rejectedValue;
    }
}
