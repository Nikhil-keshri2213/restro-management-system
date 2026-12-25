package com.restro.kitchen.entities;

import com.restro.kitchen.enums.KitchenOrderStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "kitchen_tickets")
public class KitchenTicket {

    @Id
    private String id;

    @Indexed(unique = true)
    private UUID orderId;

    private UUID restaurantId;

    private UUID sessionId;

    private UUID tableId;

    private List<KitchenTicketItem> items;

    private BigDecimal subtotal;

    private KitchenOrderStatus status;

    private Instant createdAt;

    private Instant updatedAt;
}