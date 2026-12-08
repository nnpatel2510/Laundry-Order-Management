package com.nishantpatel.laundry.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrderRulesTest {
    @Test
    void acceptsOnlyTheNextLifecycleStep() {
        assertTrue(OrderRules.isNext("PENDING", "PICKUP_ASSIGNED"));
        assertTrue(OrderRules.isNext("READY", "OUT_FOR_DELIVERY"));
        assertFalse(OrderRules.isNext("PENDING", "PROCESSING"));
        assertFalse(OrderRules.isNext("DELIVERED", "READY"));
    }
    @Test
    void limitsLifecycleStepsToResponsibleRoles() {
        assertTrue(OrderRules.mayAdvance("COLLECTED", "PROCESSING", "LAUNDRY_STAFF"));
        assertTrue(OrderRules.mayAdvance("READY", "OUT_FOR_DELIVERY", "DELIVERY_STAFF"));
        assertFalse(OrderRules.mayAdvance("PROCESSING", "READY", "DELIVERY_STAFF"));
        assertFalse(OrderRules.mayAdvance("PENDING", "PICKUP_ASSIGNED", "CUSTOMER"));
    }
    @Test
    void calculatesTaxAndActualItemAdjustmentWithTwoDecimalRounding() {
        assertEquals(new BigDecimal("5.00"), OrderRules.tax(new BigDecimal("100.00")));
        assertEquals(new BigDecimal("75.00"),
            OrderRules.scaleForActualCount(new BigDecimal("100.00"), 4, 3));
        assertEquals(new BigDecimal("100.00"),
            OrderRules.scaleForActualCount(new BigDecimal("100.00"), 0, 3));
    }
}
