
package com.restro.kitchen.enums;

public enum KitchenOrderStatus {

    CONFIRMED,
    IN_PREPARATION,
    READY,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(KitchenOrderStatus newStatus) {

        if (newStatus == null) {
            return false;
        }

        return switch (this) {
            case CONFIRMED -> newStatus == IN_PREPARATION || newStatus == CANCELLED;
            case IN_PREPARATION -> newStatus == READY || newStatus == CANCELLED;
            case READY -> newStatus == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
