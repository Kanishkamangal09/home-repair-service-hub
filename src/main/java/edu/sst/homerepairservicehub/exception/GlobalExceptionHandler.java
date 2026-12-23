package edu.sst.homerepairservicehub.exception;

import edu.sst.homerepairservicehub.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Turns every exception thrown while handling a request into the same JSON shape (ErrorResponse).
 * Spring picks the handler whose exception type is the closest match, so catchAll only runs
 * for exceptions that no other method handles.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ---------- our own exceptions ----------

    @ExceptionHandler(CustomerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCustomerProfileNotFound(CustomerProfileNotFoundException ex,
                                                                       HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(RepairRequestNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRepairRequestNotFound(RepairRequestNotFoundException ex,
                                                                     HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateCustomerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateCustomerProfileEmail(DuplicateCustomerProfileEmailException ex,
                                                                             HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request,
                Map.of("email", "is already used by another profile"));
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(InvalidRequestException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Map.of(ex.getField(), ex.getReason()));
    }

    // ---------- validation ----------

    // @Valid on a request body failed (one entry per invalid field, e.g. "name" or "tags[0]").
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(MethodArgumentNotValidException ex,
                                                              HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            addError(errors, error.getField(), error.getDefaultMessage());
        }
        for (ObjectError error : ex.getBindingResult().getGlobalErrors()) {
            addError(errors, error.getObjectName(), error.getDefaultMessage());
        }
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
    }

    // A constraint on a path variable or query parameter failed, e.g. @Positive on {id}.
    // When a method has such constraints, Spring validates its @Valid body in the same step,
    // so body field errors can arrive here too.
    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(Exception ex, HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        if (ex instanceof HandlerMethodValidationException methodValidation) {
            for (ParameterValidationResult result : methodValidation.getParameterValidationResults()) {
                if (result instanceof ParameterErrors bodyErrors) {
                    for (FieldError error : bodyErrors.getFieldErrors()) {
                        addError(errors, error.getField(), error.getDefaultMessage());
                    }
                } else {
                    String name = result.getMethodParameter().getParameterName();
                    for (MessageSourceResolvable error : result.getResolvableErrors()) {
                        addError(errors, name, error.getDefaultMessage());
                    }
                }
            }
        } else if (ex instanceof ConstraintViolationException violations) {
            for (ConstraintViolation<?> violation : violations.getConstraintViolations()) {
                addError(errors, lastName(violation.getPropertyPath()), violation.getMessage());
            }
        }
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
    }

    // The request could not be read at all: broken JSON, a value of the wrong type
    // (e.g. /api/profiles/abc), or a required query parameter that is missing.
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            return build(HttpStatus.BAD_REQUEST, "Parameter '" + mismatch.getName() + "' has an invalid value",
                    request, Map.of(mismatch.getName(), "must be " + describe(mismatch.getRequiredType())));
        }
        if (ex instanceof MissingServletRequestParameterException missing) {
            return build(HttpStatus.BAD_REQUEST, "Required parameter '" + missing.getParameterName() + "' is missing",
                    request, Map.of(missing.getParameterName(), "is required"));
        }
        // Valid JSON with a wrong type inside (e.g. "customerId": "abc"): name the field if Jackson tells us.
        if (ex.getCause() instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
            String field = jackson.getPath().get(jackson.getPath().size() - 1).getPropertyName();
            if (field != null) {
                return build(HttpStatus.BAD_REQUEST, "Request body has a value of the wrong type", request,
                        Map.of(field, "has a value of the wrong type"));
            }
        }
        return build(HttpStatus.BAD_REQUEST, "Malformed JSON request body", request, Map.of());
    }

    // ---------- other HTTP errors raised by Spring itself ----------

    // Keep the status Spring chose: 404 unknown URL, 405 wrong method, 406/415 media type, and so on.
    @ExceptionHandler({NoResourceFoundException.class, HttpRequestMethodNotSupportedException.class,
            HttpMediaTypeNotSupportedException.class, HttpMediaTypeNotAcceptableException.class,
            ErrorResponseException.class})
    public ResponseEntity<ErrorResponse> handleFrameworkHttpError(Exception ex, HttpServletRequest request) {
        // All of these implement Spring's own ErrorResponse interface, which carries the status.
        org.springframework.web.ErrorResponse springError = (org.springframework.web.ErrorResponse) ex;
        HttpStatusCode status = springError.getStatusCode();
        String message = springError.getBody().getDetail() != null ? springError.getBody().getDetail() : ex.getMessage();
        return ResponseEntity.status(status)
                .headers(springError.getHeaders()) // e.g. the Allow header on a 405
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), Map.of()));
    }

    // ---------- anything else ----------

    // A bug or an outage (e.g. the database is down). Log the details, return a safe message.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
    }

    // ---------- helpers ----------

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request,
                                                Map<String, String> errors) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
    }

    // If one field breaks two rules, keep both messages.
    private void addError(Map<String, String> errors, String field, String message) {
        errors.merge(field, message, (first, second) -> first + "; " + second);
    }

    // "findById.id" -> "id"
    private String lastName(Path path) {
        String name = null;
        for (Path.Node node : path) {
            name = node.getName();
        }
        return name;
    }

    private String describe(Class<?> type) {
        if (type == null) {
            return "a valid value";
        }
        if (List.of(Long.class, Integer.class, long.class, int.class).contains(type)) {
            return "a whole number";
        }
        return "a valid " + type.getSimpleName();
    }
}
