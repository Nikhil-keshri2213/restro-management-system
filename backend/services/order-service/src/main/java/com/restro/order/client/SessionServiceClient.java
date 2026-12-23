package com.restro.order.client;

import com.restro.order.dto.client.SessionClientResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class SessionServiceClient {

    private final RestClient restClient;

    public SessionServiceClient(
            @Qualifier("sessionRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public SessionClientResponse getSession(UUID sessionId) {

        return restClient.get()
                .uri("/api/v1/sessions/{sessionId}", sessionId)
                .retrieve()
                .body(SessionClientResponse.class);
    }

    public void recordActivity(UUID sessionId) {

        restClient.patch()
                .uri("/api/v1/sessions/{sessionId}/activity", sessionId)
                .retrieve()
                .toBodilessEntity();
    }
}
