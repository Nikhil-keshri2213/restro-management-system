package com.restro.billing.client;

import com.restro.billing.client.dto.SessionServiceSessionResponse;
import com.restro.billing.exception.ExternalServiceException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.UUID;

@Component
public class SessionServiceClient {

    private final RestClient sessionServiceRestClient;

    public SessionServiceClient(
            RestClient.Builder restClientBuilder,
            @Value("${restro.services.session-service.base-url}")
            String sessionServiceBaseUrl
    ) {
        this.sessionServiceRestClient =
                restClientBuilder
                        .baseUrl(sessionServiceBaseUrl)
                        .build();
    }

    public SessionServiceSessionResponse getSession(UUID sessionId) {

        try {
            SessionServiceSessionResponse response =
                    sessionServiceRestClient.get()
                            .uri("/api/v1/sessions/{sessionId}", sessionId)
                            .retrieve()
                            .body(SessionServiceSessionResponse.class);

            if (response == null) {
                throw new ExternalServiceException(
                        "Session Service returned an empty response",
                        new IllegalStateException("Empty session response")
                );
            }

            return response;

        } catch (ResourceAccessException ex) {
            throw new ExternalServiceException(
                    "Session Service is unavailable",
                    ex
            );

        } catch (RestClientException ex) {
            throw new ExternalServiceException(
                    "Failed to retrieve session details from Session Service",
                    ex
            );
        }
    }
}