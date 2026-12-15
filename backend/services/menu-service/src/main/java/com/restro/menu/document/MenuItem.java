package com.restro.menu.document;

import com.restro.menu.enums.MenuCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "menu_items")
@CompoundIndexes({
        @CompoundIndex(
                name = "restaurant_available_idx",
                def = "{'restaurantId': 1, 'available': 1}"
        ),
        @CompoundIndex(
                name = "restaurant_category_available_idx",
                def = "{'restaurantId': 1, 'category': 1, 'available': 1}"
        )
})
public class MenuItem {

    @Id
    private String id;

    @Indexed
    private UUID restaurantId;

    private String name;

    private String description;

    private MenuCategory category;

    private BigDecimal price;

    private String imageUrl;

    private Boolean vegetarian;

    private Boolean available;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}