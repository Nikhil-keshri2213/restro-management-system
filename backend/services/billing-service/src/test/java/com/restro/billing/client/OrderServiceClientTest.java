
package com.restro.billing.client;

import com.restro.billing.client.dto.OrderServiceOrderResponse;
import com.restro.billing.exception.ExternalServiceException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OrderServiceClientTest {

    private MockRestServiceServer mockServer;
    private OrderServiceClient orderServiceClient;

    private UUID sessionId;

    private static final String BASE_URL =
            "http://localhost:8084";

    @BeforeEach
    void setUp() {

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL);

        mockServer = MockRestServiceServer
                .bindTo(builder)
                .build();

        orderServiceClient = new OrderServiceClient(
                builder.build()
        );

        sessionId = UUID.randomUUID();
    }

    // ==========================================
    // SUCCESSFUL RESPONSE
    // ==========================================

    @Test
    void getOrdersBySessionId_shouldReturnOrders() {

        String responseBody = """
                [
                    {
                        "id": "11111111-1111-1111-1111-111111111111",
                        "restaurantId": "22222222-2222-2222-2222-222222222222",
                        "sessionId": "%s",
                        "tableId": "33333333-3333-3333-3333-333333333333",
                        "status": "COMPLETED",
                        "items": [],
                        "subtotal": 250.00,
                        "createdAt": null,
                        "updatedAt": null
                    }
                ]
                """.formatted(sessionId);

        mockServer.expect(requestTo(
                        BASE_URL + "/api/v1/orders/session/" + sessionId))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        responseBody,
                        MediaType.APPLICATION_JSON
                ));

        List<OrderServiceOrderResponse> orders =
                orderServiceClient.getOrdersBySessionId(sessionId);

        assertNotNull(orders);
        assertEquals(1, orders.size());
        assertEquals("COMPLETED", orders.get(0).status());
        assertEquals(sessionId, orders.get(0).sessionId());

        mockServer.verify();
    }

    // ==========================================
    // EMPTY RESPONSE
    // ==========================================

    @Test
    void getOrdersBySessionId_shouldReturnEmptyListWhenResponseIsEmpty() {

        mockServer.expect(requestTo(
                        BASE_URL + "/api/v1/orders/session/" + sessionId))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withNoContent());

        List<OrderServiceOrderResponse> orders =
                orderServiceClient.getOrdersBySessionId(sessionId);

        assertNotNull(orders);
        assertTrue(orders.isEmpty());

        mockServer.verify();
    }

    // ==========================================
    // ORDER SERVICE HTTP ERROR
    // ==========================================

    @Test
    void getOrdersBySessionId_shouldThrowExceptionOnServerError() {

        mockServer.expect(requestTo(
                        BASE_URL + "/api/v1/orders/session/" + sessionId))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withServerError());

        assertThrows(
                ExternalServiceException.class,
                () -> orderServiceClient.getOrdersBySessionId(sessionId)
        );

        mockServer.verify();
    }

    // ==========================================
    // ORDER SERVICE UNAVAILABLE
    // ==========================================

    @Test
    void getOrdersBySessionId_shouldThrowExceptionWhenServiceIsUnavailable() {

        mockServer.expect(requestTo(
                        BASE_URL + "/api/v1/orders/session/" + sessionId))
                .andExpect(method(HttpMethod.GET))
                .andRespond(request -> {
                    throw new IOException("Connection refused");
                });

        assertThrows(
                ExternalServiceException.class,
                () -> orderServiceClient.getOrdersBySessionId(sessionId)
        );

        mockServer.verify();
    }
}
