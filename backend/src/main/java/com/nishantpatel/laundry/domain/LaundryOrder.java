package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "laundry_orders")
public class LaundryOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "order_code", nullable = false, unique = true) private String orderCode;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private UserAccount customer;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "address_id")
    private CustomerAddress address;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pickup_slot_id")
    private PickupSlot pickupSlot;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pickup_staff_id")
    private UserAccount pickupStaff;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "laundry_staff_id")
    private UserAccount laundryStaff;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_staff_id")
    private UserAccount deliveryStaff;
    @Column(nullable = false) private String status = "PENDING";
    @Column(name = "estimated_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal estimatedTotal = BigDecimal.ZERO;
    @Column(name = "actual_weight_kg", precision = 8, scale = 2) private BigDecimal actualWeightKg;
    @Column(name = "actual_item_count") private Integer actualItemCount;
    private String notes;
    @Column(name = "delivery_otp") private String deliveryOtp;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false) private Instant updatedAt = Instant.now();
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();
    public LaundryOrder() {}
    public Long getId() {
        return id;
    }
    public String getOrderCode() {
        return orderCode;
    }
    public void setOrderCode(String v) {
        orderCode = v;
    }
    public UserAccount getCustomer() {
        return customer;
    }
    public void setCustomer(UserAccount v) {
        customer = v;
    }
    public CustomerAddress getAddress() {
        return address;
    }
    public void setAddress(CustomerAddress v) {
        address = v;
    }
    public PickupSlot getPickupSlot() {
        return pickupSlot;
    }
    public void setPickupSlot(PickupSlot v) {
        pickupSlot = v;
    }
    public UserAccount getPickupStaff() {
        return pickupStaff;
    }
    public void setPickupStaff(UserAccount v) {
        pickupStaff = v;
    }
    public UserAccount getLaundryStaff() {
        return laundryStaff;
    }
    public void setLaundryStaff(UserAccount v) {
        laundryStaff = v;
    }
    public UserAccount getDeliveryStaff() {
        return deliveryStaff;
    }
    public void setDeliveryStaff(UserAccount v) {
        deliveryStaff = v;
    }
    public String getStatus() {
        return status;
    }
    public void setStatus(String v) {
        status = v;
    }
    public BigDecimal getEstimatedTotal() {
        return estimatedTotal;
    }
    public void setEstimatedTotal(BigDecimal v) {
        estimatedTotal = v;
    }
    public BigDecimal getActualWeightKg() {
        return actualWeightKg;
    }
    public void setActualWeightKg(BigDecimal v) {
        actualWeightKg = v;
    }
    public Integer getActualItemCount() {
        return actualItemCount;
    }
    public void setActualItemCount(Integer v) {
        actualItemCount = v;
    }
    public String getNotes() {
        return notes;
    }
    public void setNotes(String v) {
        notes = v;
    }
    public String getDeliveryOtp() {
        return deliveryOtp;
    }
    public void setDeliveryOtp(String v) {
        deliveryOtp = v;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
    public Instant getUpdatedAt() {
        return updatedAt;
    }
    public List<OrderItem> getItems() {
        return items;
    }
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }
}
