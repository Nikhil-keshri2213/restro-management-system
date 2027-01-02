package com.restro.session.mapper;

import com.restro.session.dto.response.DiningSessionResponse;
import com.restro.session.entities.DiningSession;
import org.springframework.stereotype.Component;

@Component
public class DiningSessionMapper {
    public DiningSessionResponse toResponse(DiningSession session) {
    return new DiningSessionResponse(
            session.getId(),
            session.getTableId(),
            session.getCustomerName(),
            session.getCustomerEmail(),
            session.getNumberOfPeople(),
            session.getStatus(),
            session.getStartedAt(),
            session.getLastActivityAt(),
            session.isOrderPlaced(),
            session.getClosedAt()
    );
}
}