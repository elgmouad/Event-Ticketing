package com.eventticketing.auth.api;

import com.eventticketing.auth.service.EmailAlreadyRegisteredException;
import com.eventticketing.auth.service.InvalidCredentialsException;
import com.eventticketing.auth.service.InvalidRefreshTokenException;
import com.eventticketing.auth.service.OrganizerRequestProblem;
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

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    ProblemDetail emailAlreadyRegistered(EmailAlreadyRegisteredException exception) {
        return problem(HttpStatus.CONFLICT, "email-already-registered", "Email already registered", exception);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail invalidCredentials(InvalidCredentialsException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "invalid-credentials", "Sign in failed", exception);
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    ProblemDetail invalidRefreshToken(InvalidRefreshTokenException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "session-ended", "Session ended", exception);
    }

    @ExceptionHandler(CsrfRejectedException.class)
    ProblemDetail csrfRejected(CsrfRejectedException exception) {
        return problem(HttpStatus.FORBIDDEN, "csrf-rejected", "Request rejected", exception);
    }

    @ExceptionHandler(OrganizerRequestProblem.class)
    ProblemDetail organizerRequest(OrganizerRequestProblem exception) {
        return problem(HttpStatus.valueOf(exception.kind().status()), exception.kind().type(),
                "Organizer request refused", exception);
    }

    /** Another transaction decided the same request first. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail concurrentChange(OptimisticLockingFailureException exception) {
        return organizerRequest(new OrganizerRequestProblem(OrganizerRequestProblem.Kind.ALREADY_PROCESSED));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "The request contains invalid data.");
        problem.setType(URI.create(TYPE_PREFIX + "invalid-request"));
        problem.setTitle("Invalid request");
        // Field names and messages only: submitted values are not repeated in the response.
        List<FieldViolation> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    private static ProblemDetail problem(HttpStatus status, String type, String title, RuntimeException cause) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, cause.getMessage());
        problem.setType(URI.create(TYPE_PREFIX + type));
        problem.setTitle(title);
        return problem;
    }

    record FieldViolation(String field, String message) {
    }
}
