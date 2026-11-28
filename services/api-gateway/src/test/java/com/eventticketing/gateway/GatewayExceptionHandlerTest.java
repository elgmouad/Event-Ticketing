package com.eventticketing.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpServerErrorException;

class GatewayExceptionHandlerTest {

    private final GatewayExceptionHandler handler = new GatewayExceptionHandler();

    @Test
    void keepsTheStatusAndHidesTheInternalMessage() {
        HttpServerErrorException error =
                new HttpServerErrorException(HttpStatus.SERVICE_UNAVAILABLE, "no instance of internal-name");

        ResponseEntity<ProblemDetail> response = handler.handleServerError(error);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(503);
        assertThat(String.valueOf(response.getBody())).doesNotContain("internal-name");
    }
}
