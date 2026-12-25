
package com.restro.kitchen.client;

import com.restro.kitchen.enums.KitchenOrderStatus;
import com.restro.kitchen.exception.ExternalServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class OrderServiceClientTest {

    private OrderServiceClient orderServiceClient;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();

        mockServer = MockRestServiceServer.bindTo(builder).build();

        RestClient restClient = builder
                .baseUrl("http://localhost:8084")
                .build();

        orderServiceClient = new OrderServiceClient(restClient);
    }

    @Test
    void updateOrderStatus_shouldSendPatchRequestSuccessfully() {
        UUID orderId = UUID.randomUUID();

        mockServer.expect(requestTo(
                        "http://localhost:8084/api/v1/orders/" + orderId + "/status"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                            "status": "IN_PREPARATION"
                        }
                        """))
                .andRespond(withNoContent());

        orderServiceClient.updateOrderStatus(
                orderId,
                KitchenOrderStatus.IN_PREPARATION
        );

        mockServer.verify();
    }

    @Test
    void updateOrderStatus_shouldThrowExternalServiceException_whenServerReturns500() {
        UUID orderId = UUID.randomUUID();

        mockServer.expect(requestTo(
                        "http://localhost:8084/api/v1/orders/" + orderId + "/status"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(
                ExternalServiceException.class,
                () -> orderServiceClient.updateOrderStatus(
                        orderId,
                        KitchenOrderStatus.READY
                )
        );

        mockServer.verify();
    }

    @Test
    void updateOrderStatus_shouldThrowExternalServiceException_whenClientReturns400() {
        UUID orderId = UUID.randomUUID();

        mockServer.expect(requestTo(
                        "http://localhost:8084/api/v1/orders/" + orderId + "/status"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThrows(
                ExternalServiceException.class,
                () -> orderServiceClient.updateOrderStatus(
                        orderId,
                        KitchenOrderStatus.READY
                )
        );

        mockServer.verify();
    }

    @Test
    void updateOrderStatus_shouldThrowExternalServiceException_whenConnectionFails() {
        UUID orderId = UUID.randomUUID();

        mockServer.expect(requestTo(
                        "http://localhost:8084/api/v1/orders/" + orderId + "/status"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(request -> {
                    throw new IOException("Connection refused");
                });

        assertThrows(
                ExternalServiceException.class,
                () -> orderServiceClient.updateOrderStatus(
                        orderId,
                        KitchenOrderStatus.IN_PREPARATION
                )
        );

        mockServer.verify();
    }
}
