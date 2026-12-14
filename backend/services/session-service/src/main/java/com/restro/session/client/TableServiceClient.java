package com.restro.session.client;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TableServiceClient {

    private final RestClient.Builder restClientBuilder;

    @Value("${restro.services.table-service.base-url}")
    private String tableServiceBaseUrl;

    public boolean tableExists(UUID tableId) {

        RestClient restClient = restClientBuilder
                .baseUrl(tableServiceBaseUrl)
                .build();

        try {
            restClient.get()
                    .uri("/api/v1/tables/{tableId}", tableId)
                    .retrieve()
                    .toBodilessEntity();

            return true;

        } catch (HttpClientErrorException.NotFound exception) {
            return false;
        }
    }
}