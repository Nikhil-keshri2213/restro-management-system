
package com.restro.menu.dto.request;

import com.restro.menu.enums.MenuCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateMenuItemRequest(

        @NotNull
        UUID restaurantId,

        @NotBlank
        @Size(max = 100)
        String name,

        @Size(max = 500)
        String description,

        @NotNull
        MenuCategory category,

        @NotNull
        @DecimalMin(value = "0.01")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price,

        @Size(max = 500)
        @Pattern(
                regexp = "^(https?://.*)?$",
                message = "Image URL must be a valid HTTP or HTTPS URL"
        )
        String imageUrl,

        @NotNull
        Boolean vegetarian,

        @NotNull
        Boolean available

) {
}
