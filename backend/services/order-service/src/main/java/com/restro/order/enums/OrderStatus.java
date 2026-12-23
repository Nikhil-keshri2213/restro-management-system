package com.restro.order.enums;

public enum OrderStatus {
    CONFIRMED,
    IN_PREPARATION,
    READY,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus next) {
        if (next == null || next == this) return false;
        return switch (this) {
            case CONFIRMED -> next == IN_PREPARATION || next == CANCELLED;
            case IN_PREPARATION -> next == READY || next == CANCELLED;
            case READY -> next == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
