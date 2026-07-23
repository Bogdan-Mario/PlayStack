package com.team4.api.common;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/**
 * Traduce exceptiile in raspunsuri JSON {@link ApiError} consistente pentru toate endpoint-urile.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(ApiError.of(ex.getCode(), ex.getMessage()));
    }

    /** Bean-validation pe body (@Valid @RequestBody). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        List<ApiError.FieldIssue> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ApiError.FieldIssue(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest()
                .body(new ApiError("VALIDATION_ERROR", "The request payload is invalid.", details));
    }

    /**
     * Validare la nivel de metoda (@Validated + @Min/@Max pe parametri de
     * query/path). Fara acest handler, Spring lasa exceptia sa propage si
     * raspunsul devine 500 in loc de 400.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException ex) {
        List<ApiError.FieldIssue> details = ex.getConstraintViolations().stream()
                .map(v -> new ApiError.FieldIssue(leafNode(v), v.getMessage()))
                .toList();
        return ResponseEntity.badRequest()
                .body(new ApiError("VALIDATION_ERROR", "The request parameters are invalid.", details));
    }

    /**
     * Tip gresit pentru un parametru de path/query (ex: UUID malformat,
     * numar asteptat dar primit text). Spring l-ar rezolva ca 400 dar cu corp
     * gol; il transformam in acelasi ApiError consistent.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String type = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "expected type";
        ApiError.FieldIssue issue = new ApiError.FieldIssue(ex.getName(), "must be a valid " + type);
        return ResponseEntity.badRequest()
                .body(new ApiError("VALIDATION_ERROR", "A request parameter has an invalid value.", List.of(issue)));
    }

    /** Body JSON malformat sau lipsa. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(ApiError.of("VALIDATION_ERROR", "The request body is missing or malformed."));
    }

    private static String leafNode(ConstraintViolation<?> violation) {
        String field = null;
        for (Path.Node node : violation.getPropertyPath()) {
            field = node.getName();
        }
        return field;
    }
}
