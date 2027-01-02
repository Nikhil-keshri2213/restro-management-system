
package com.restro.session.client;

import com.restro.session.client.dto.TableServiceResponse;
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

    public TableServiceResponse getTable(UUID tableId) {

        RestClient restClient = restClientBuilder
                .baseUrl(tableServiceBaseUrl)
                .build();

        try {
            return restClient.get()
                    .uri("/api/v1/tables/{tableId}", tableId)
                    .retrieve()
                    .body(TableServiceResponse.class);

        } catch (HttpClientErrorException.NotFound exception) {
            return null;
        }
    }
}
