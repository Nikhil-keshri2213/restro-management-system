
package com.restro.kitchen.client;

import com.restro.kitchen.enums.KitchenOrderStatus;
import com.restro.kitchen.exception.ExternalServiceException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class OrderServiceClient {

    private final RestClient orderServiceRestClient;

    public OrderServiceClient(RestClient orderServiceRestClient) {
        this.orderServiceRestClient = orderServiceRestClient;
    }

    public void updateOrderStatus(
            UUID orderId,
            KitchenOrderStatus status) {

        try {
            orderServiceRestClient.patch()
                    .uri("/api/v1/orders/{orderId}/status", orderId)
                    .body(new UpdateOrderStatusRequest(status))
                    .retrieve()
                    .toBodilessEntity();

        } catch (ResourceAccessException | HttpServerErrorException exception) {

            throw new ExternalServiceException(
                    "Order Service is unavailable. Unable to update order status.",
                    exception
            );

        } catch (HttpClientErrorException exception) {

            throw new ExternalServiceException(
                    "Order Service rejected the status update: "
                            + exception.getResponseBodyAsString(),
                    exception
            );
        }
    }

    private record UpdateOrderStatusRequest(KitchenOrderStatus status) {
    }
}
