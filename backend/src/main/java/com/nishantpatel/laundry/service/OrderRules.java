package com.nishantpatel.laundry.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;

public final class OrderRules {
    private static final BigDecimal TAX_RATE = new BigDecimal("0.05");
    private static final int MONEY_SCALE = 2;

    private static final Map<String, String> NEXT_STATUS = Map.ofEntries(
        Map.entry("PENDING", "PICKUP_ASSIGNED"),
        Map.entry("PICKUP_ASSIGNED", "COLLECTED"),
        Map.entry("COLLECTED", "PROCESSING"),
        Map.entry("PROCESSING", "READY"),
        Map.entry("READY", "OUT_FOR_DELIVERY"),
        Map.entry("OUT_FOR_DELIVERY", "DELIVERED"));

    private static final Map<String, Set<String>> ALLOWED_ACTORS = Map.of(
        "PENDING", Set.of("ADMIN"),
        "PICKUP_ASSIGNED", Set.of("DELIVERY_STAFF", "ADMIN"),
        "COLLECTED", Set.of("LAUNDRY_STAFF", "ADMIN"),
        "PROCESSING", Set.of("LAUNDRY_STAFF", "ADMIN"),
        "READY", Set.of("DELIVERY_STAFF", "ADMIN"));

    private OrderRules() {}

    public static boolean isNext(String fromStatus, String toStatus) {
        return toStatus != null && toStatus.equals(NEXT_STATUS.get(fromStatus));
    }

    public static boolean mayAdvance(String fromStatus, String toStatus, String role) {
        return isNext(fromStatus, toStatus)
            && ALLOWED_ACTORS.getOrDefault(fromStatus, Set.of()).contains(role);
    }

    public static BigDecimal tax(BigDecimal subtotal) {
        return subtotal.multiply(TAX_RATE).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal scaleForActualCount(
        BigDecimal subtotal, int requestedCount, Integer actualCount) {
        if (actualCount == null || requestedCount <= 0) {
            return subtotal;
        }

        return subtotal.multiply(BigDecimal.valueOf(actualCount))
            .divide(BigDecimal.valueOf(requestedCount), MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
