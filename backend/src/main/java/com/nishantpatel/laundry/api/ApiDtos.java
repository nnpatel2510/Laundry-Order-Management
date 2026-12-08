package com.nishantpatel.laundry.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}

    public record RegisterRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email String email,
        @Size(max = 30) String phone,
        @NotBlank @Size(min = 8, max = 100) String password) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record UserView(Long id, String fullName, String email, String phone, String role) {}

    public record StaffRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email String email,
        @Size(max = 30) String phone,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotBlank @Pattern(regexp = "LAUNDRY_STAFF|DELIVERY_STAFF") String role) {}

    public record AuthResponse(String token, UserView user) {}

    public record ServiceView(
        Long id, String name, String description, String unit, BigDecimal price, boolean active) {}

    public record ServiceRequest(
        @NotBlank String name,
        @Size(max = 500) String description,
        @NotBlank String unit,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        Boolean active) {}

    public record AddressRequest(
        @NotBlank String label,
        @NotBlank String line1,
        String line2,
        @NotBlank String city,
        @NotBlank String postalCode,
        String instructions) {}

    public record AddressView(
        Long id,
        String label,
        String line1,
        String line2,
        String city,
        String postalCode,
        String instructions) {}

    public record SlotView(
        Long id, LocalDateTime startsAt, LocalDateTime endsAt, int capacity, int remaining) {}

    public record OrderLineRequest(
        @NotNull Long serviceId, @NotBlank String garmentType, @Min(1) @Max(100) int quantity) {}

    public record CreateOrderRequest(
        @NotNull Long addressId,
        @NotNull Long pickupSlotId,
        @NotEmpty List<@Valid OrderLineRequest> items,
        @Size(max = 500) String notes) {}

    public record ItemView(
        Long id,
        Long serviceId,
        String serviceName,
        String garmentType,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal) {}

    public record OrderView(
        Long id,
        String orderCode,
        String status,
        BigDecimal estimatedTotal,
        BigDecimal actualWeightKg,
        Integer actualItemCount,
        String notes,
        Instant createdAt,
        LocalDateTime pickupStartsAt,
        AddressView address,
        Long pickupStaffId,
        String pickupStaffName,
        Long laundryStaffId,
        String laundryStaffName,
        Long deliveryStaffId,
        String deliveryStaffName,
        String deliveryOtp,
        List<ItemView> items) {}

    public record HistoryView(
        String fromStatus, String toStatus, String changedBy, String note, Instant changedAt) {}

    public record StatusRequest(@NotBlank String status, @Size(max = 500) String note) {}

    public record AssignRequest(Long pickupStaffId, Long laundryStaffId, Long deliveryStaffId) {}

    public record MeasurementRequest(
        @DecimalMin("0.01") BigDecimal actualWeightKg, @Min(1) Integer actualItemCount) {}

    public record DeliveryConfirmRequest(@NotBlank String otp) {}

    public record InvoiceView(
        String invoiceNumber,
        String orderCode,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal total,
        Instant issuedAt,
        List<ItemView> items) {}

    public record PaymentRequest(@NotBlank String method) {}

    public record PaymentView(
        String receiptNumber,
        String orderCode,
        BigDecimal amount,
        String method,
        String status,
        Instant paidAt) {}

    public record PageView<T>(
        List<T> content, int page, int size, long totalElements, int totalPages) {}

    public record DashboardView(
        long totalOrders,
        long pendingOrders,
        long processingOrders,
        long readyOrders,
        BigDecimal revenue,
        List<OrderView> recentOrders) {}

    public record ErrorView(
        Instant timestamp, int status, String error, String message, String path) {}
}
