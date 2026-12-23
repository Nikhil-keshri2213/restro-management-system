package com.restro.order.client;

import com.restro.order.dto.client.MenuItemClientResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class MenuServiceClient {

    private final RestClient restClient;

    public MenuServiceClient(
            @Qualifier("menuRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public MenuItemClientResponse getMenuItem(String menuItemId) {

        return restClient.get()
                .uri("/api/v1/menu/items/{itemId}", menuItemId)
                .retrieve()
                .body(MenuItemClientResponse.class);
    }
}
