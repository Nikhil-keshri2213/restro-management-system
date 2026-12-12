package com.restro.table.mapper;

import com.restro.table.dto.request.CreateTableRequest;
import com.restro.table.dto.response.TableResponse;
import com.restro.table.entities.RestaurantTable;
import org.springframework.stereotype.Component;

@Component
public class RestaurantTableMapper {

    public RestaurantTable toEntity(CreateTableRequest request) {
        RestaurantTable table = new RestaurantTable();

        table.setRestaurantId(request.restaurantId());
        table.setTableNumber(request.tableNumber());
        table.setCapacity(request.capacity());

        return table;
    }

    public TableResponse toResponse(RestaurantTable table) {
        return new TableResponse(
                table.getId(),
                table.getRestaurantId(),
                table.getTableNumber(),
                table.getCapacity(),
                table.getStatus(),
                table.getCreatedAt(),
                table.getUpdatedAt()
        );
    }
}