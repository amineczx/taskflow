package com.amine.taskflow.common.exception;

import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/** A business failure that maps to an HTTP status; {@link GlobalExceptionHandler} renders it. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final transient List<FieldError> errors;
    /** Extra members of the problem detail. */
    private final transient Map<String, Object> properties;

    protected ApiException(HttpStatus status, String detail, List<FieldError> errors) {
        super(detail);
        this.status = status;
        this.errors = errors;
        this.properties = Map.of();
    }

    protected ApiException(String conflictDetail, Map<String, Object> properties) {
        super(conflictDetail);
        this.status = HttpStatus.CONFLICT;
        this.errors = List.of();
        this.properties = properties;
    }

    public static ApiException badRequest(String detail) {
        return new ApiException(HttpStatus.BAD_REQUEST, detail, List.of());
    }

    public static ApiException invalidField(String field, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "La requête contient des champs invalides",
                List.of(new FieldError(field, message)));
    }

    public static ApiException unauthorized(String detail) {
        return new ApiException(HttpStatus.UNAUTHORIZED, detail, List.of());
    }

    public static ApiException forbidden(String detail) {
        return new ApiException(HttpStatus.FORBIDDEN, detail, List.of());
    }

    public static ApiException notFound(String detail) {
        return new ApiException(HttpStatus.NOT_FOUND, detail, List.of());
    }

    public static ApiException gone(String detail) {
        return new ApiException(HttpStatus.GONE, detail, List.of());
    }

    public static ApiException conflict(String detail) {
        return new ApiException(HttpStatus.CONFLICT, detail, List.of());
    }

    public static ApiException conflict(String field, String message) {
        return new ApiException(HttpStatus.CONFLICT, message, List.of(new FieldError(field, message)));
    }
}
