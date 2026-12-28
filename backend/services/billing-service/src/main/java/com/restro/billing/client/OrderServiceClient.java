
package com.restro.billing.client;

import com.restro.billing.client.dto.OrderServiceOrderResponse;
import com.restro.billing.exception.ExternalServiceException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.UUID;

@Component
public class OrderServiceClient {

    private final RestClient orderServiceRestClient;

    public OrderServiceClient(RestClient orderServiceRestClient) {
        this.orderServiceRestClient = orderServiceRestClient;
    }

    public List<OrderServiceOrderResponse> getOrdersBySessionId(
            UUID sessionId
    ) {
        try {
            List<OrderServiceOrderResponse> orders =
                    orderServiceRestClient.get()
                            .uri("/api/v1/orders/session/{sessionId}", sessionId)
                            .retrieve()
                            .body(new org.springframework.core.ParameterizedTypeReference<
                                    List<OrderServiceOrderResponse>>() {});

            return orders != null ? orders : List.of();

        } catch (ResourceAccessException ex) {
            throw new ExternalServiceException(
                    "Order Service is unavailable",
                    ex
            );
        } catch (RestClientException ex) {
            throw new ExternalServiceException(
                    "Failed to retrieve orders from Order Service",
                    ex
            );
        }
    }
}
