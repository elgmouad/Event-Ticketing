package com.eventticketing.gateway;

import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpServerErrorException;

/**
 * Returns the status of errors raised by the gateway itself, such as 503 when a service has no
 * available instance. The response body follows Problem Details (RFC 9457) and exposes no
 * internal information. Responses sent by the services are forwarded unchanged.
 */
@RestControllerAdvice
class GatewayExceptionHandler {

    @ExceptionHandler(HttpServerErrorException.class)
    ResponseEntity<ProblemDetail> handleServerError(HttpServerErrorException exception) {
        ProblemDetail problem = ProblemDetail.forStatus(exception.getStatusCode());
        return ResponseEntity.status(exception.getStatusCode())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
