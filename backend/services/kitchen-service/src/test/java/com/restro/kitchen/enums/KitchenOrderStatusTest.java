package com.restro.kitchen.enums;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KitchenOrderStatusTest {

    @Test
    void confirmed_shouldAllowInPreparation() {
        assertTrue(KitchenOrderStatus.CONFIRMED
                .canTransitionTo(KitchenOrderStatus.IN_PREPARATION));
    }

    @Test
    void confirmed_shouldAllowCancellation() {
        assertTrue(KitchenOrderStatus.CONFIRMED
                .canTransitionTo(KitchenOrderStatus.CANCELLED));
    }

    @Test
    void inPreparation_shouldAllowReady() {
        assertTrue(KitchenOrderStatus.IN_PREPARATION
                .canTransitionTo(KitchenOrderStatus.READY));
    }

    @Test
    void inPreparation_shouldAllowCancellation() {
        assertTrue(KitchenOrderStatus.IN_PREPARATION
                .canTransitionTo(KitchenOrderStatus.CANCELLED));
    }

    @Test
    void ready_shouldAllowCompletion() {
        assertTrue(KitchenOrderStatus.READY
                .canTransitionTo(KitchenOrderStatus.COMPLETED));
    }

    @Test
    void confirmed_shouldRejectReady() {
        assertFalse(KitchenOrderStatus.CONFIRMED
                .canTransitionTo(KitchenOrderStatus.READY));
    }

    @Test
    void completed_shouldRejectFurtherTransitions() {
        assertFalse(KitchenOrderStatus.COMPLETED
                .canTransitionTo(KitchenOrderStatus.IN_PREPARATION));

        assertFalse(KitchenOrderStatus.COMPLETED
                .canTransitionTo(KitchenOrderStatus.CANCELLED));
    }

    @Test
    void cancelled_shouldRejectFurtherTransitions() {
        assertFalse(KitchenOrderStatus.CANCELLED
                .canTransitionTo(KitchenOrderStatus.CONFIRMED));
    }

    @Test
    void anyStatus_shouldRejectNullTarget() {
        for (KitchenOrderStatus status : KitchenOrderStatus.values()) {
            assertFalse(status.canTransitionTo(null));
        }
    }
}
