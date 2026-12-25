
package com.restro.kitchen.service;

import com.restro.kitchen.client.OrderServiceClient;
import com.restro.kitchen.dto.response.KitchenTicketItemResponse;
import com.restro.kitchen.dto.response.KitchenTicketResponse;
import com.restro.kitchen.entities.KitchenTicket;
import com.restro.kitchen.enums.KitchenOrderStatus;
import com.restro.kitchen.exception.KitchenTicketNotFoundException;
import com.restro.kitchen.repository.KitchenTicketRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class KitchenTicketService {

        private final KitchenTicketRepository repository;
        private final OrderServiceClient orderServiceClient;

        public KitchenTicketService(
                        KitchenTicketRepository repository,
                        OrderServiceClient orderServiceClient) {
                this.repository = repository;
                this.orderServiceClient = orderServiceClient;
        }

        public List<KitchenTicketResponse> getTicketsByRestaurant(
                        UUID restaurantId) {

                return repository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId)
                                .stream()
                                .map(this::mapToResponse)
                                .toList();
        }

        public List<KitchenTicketResponse> getTicketsByRestaurantAndStatus(
                        UUID restaurantId,
                        KitchenOrderStatus status) {

                return repository
                                .findByRestaurantIdAndStatusOrderByCreatedAtAsc(
                                                restaurantId, status)
                                .stream()
                                .map(this::mapToResponse)
                                .toList();
        }

        public KitchenTicketResponse getTicketByOrderId(UUID orderId) {

                KitchenTicket ticket = repository.findByOrderId(orderId)
                                .orElseThrow(() -> new KitchenTicketNotFoundException(
                                                "Kitchen ticket not found for order: " + orderId));
                return mapToResponse(ticket);
        }

        public KitchenTicketResponse updateTicketStatus(
                        UUID orderId,
                        KitchenOrderStatus newStatus) {

                KitchenTicket ticket = repository.findByOrderId(orderId)
                                .orElseThrow(() -> new KitchenTicketNotFoundException(
                                                "Kitchen ticket not found for order: " + orderId));

                KitchenOrderStatus currentStatus = ticket.getStatus();

                if (!currentStatus.canTransitionTo(newStatus)) {
                        throw new IllegalArgumentException(
                                        "Invalid kitchen status transition: "
                                                        + currentStatus + " -> " + newStatus);
                }

                // Update Order Service first.
                orderServiceClient.updateOrderStatus(orderId, newStatus);

                // Update Kitchen MongoDB only after Order Service succeeds.
                ticket.setStatus(newStatus);
                ticket.setUpdatedAt(Instant.now());

                KitchenTicket updatedTicket = repository.save(ticket);

                return mapToResponse(updatedTicket);
        }

        private KitchenTicketResponse mapToResponse(KitchenTicket ticket) {

                List<KitchenTicketItemResponse> items = ticket.getItems()
                                .stream()
                                .map(item -> new KitchenTicketItemResponse(
                                                item.getMenuItemId(),
                                                item.getItemName(),
                                                item.getQuantity(),
                                                item.getUnitPrice(),
                                                item.getLineTotal()))
                                .toList();

                return new KitchenTicketResponse(
                                ticket.getId(),
                                ticket.getOrderId(),
                                ticket.getRestaurantId(),
                                ticket.getSessionId(),
                                ticket.getTableId(),
                                items,
                                ticket.getSubtotal(),
                                ticket.getStatus(),
                                ticket.getCreatedAt(),
                                ticket.getUpdatedAt());
        }
}
