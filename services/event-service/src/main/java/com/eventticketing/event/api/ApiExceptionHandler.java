package com.eventticketing.event.api;

import com.eventticketing.event.model.EventRuleViolationException;
import com.eventticketing.event.service.EventNotFoundException;
import com.eventticketing.event.service.OutdatedVersionException;
import java.net.URI;
import java.util.List;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Returns errors as Problem Details (RFC 9457). */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String TYPE_PREFIX = "urn:event-ticketing:problem:";

    @ExceptionHandler(EventNotFoundException.class)
    ProblemDetail notFound(EventNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "event-not-found", "Event not found", exception.getMessage());
    }

    @ExceptionHandler(EventRuleViolationException.class)
    ProblemDetail ruleViolation(EventRuleViolationException exception) {
        return problem(HttpStatus.CONFLICT, "event-rule", "Change not allowed", exception.getMessage());
    }

    @ExceptionHandler({OutdatedVersionException.class, OptimisticLockingFailureException.class})
    ProblemDetail outdated(RuntimeException exception) {
        return problem(HttpStatus.PRECONDITION_FAILED, "outdated-version", "Outdated version",
                new OutdatedVersionException().getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "The request contains invalid data.");
        problem.setType(URI.create(TYPE_PREFIX + "invalid-request"));
        problem.setTitle("Invalid request");
        List<FieldViolation> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    private static ProblemDetail problem(HttpStatus status, String type, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_PREFIX + type));
        problem.setTitle(title);
        return problem;
    }

    record FieldViolation(String field, String message) {
    }
}
