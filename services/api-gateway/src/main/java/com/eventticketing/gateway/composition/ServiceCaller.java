package com.eventticketing.gateway.composition;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Reads a JSON object from a service found through service discovery. */
@Component
class ServiceCaller {

    static class NoInstanceException extends RuntimeException {

        NoInstanceException(String service) {
            super("No instance of " + service);
        }
    }

    private final LoadBalancerClient loadBalancer;
    private final RestClient client;

    ServiceCaller(LoadBalancerClient loadBalancer) {
        this.loadBalancer = loadBalancer;
        // Short time limits: a slow service must not keep the page waiting.
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        requests.setReadTimeout(Duration.ofSeconds(2));
        this.client = RestClient.builder().requestFactory(requests).build();
    }

    Map<String, Object> get(String service, String path, Object variable, String authorization) {
        ServiceInstance instance = loadBalancer.choose(service);
        if (instance == null) {
            throw new NoInstanceException(service);
        }
        Map<String, Object> body = client.get()
                .uri(instance.getUri() + path, variable)
                .headers(headers -> {
                    if (authorization != null) {
                        headers.set(HttpHeaders.AUTHORIZATION, authorization);
                    }
                })
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {
                });
        return body == null ? Map.of() : body;
    }
}
