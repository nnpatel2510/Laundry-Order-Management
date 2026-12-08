package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
public class PaymentRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private LaundryOrder order;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal amount;
    @Column(nullable = false) private String method;
    @Column(nullable = false) private String status;
    @Column(name = "receipt_number", nullable = false, unique = true) private String receiptNumber;
    @Column(name = "paid_at") private Instant paidAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    public PaymentRecord() {}
    public PaymentRecord(LaundryOrder o, BigDecimal a, String m, String s, String r) {
        order = o;
        amount = a;
        method = m;
        status = s;
        receiptNumber = r;
        if ("PAID".equals(s))
            paidAt = Instant.now();
    }
    public Long getId() {
        return id;
    }
    public LaundryOrder getOrder() {
        return order;
    }
    public BigDecimal getAmount() {
        return amount;
    }
    public String getMethod() {
        return method;
    }
    public String getStatus() {
        return status;
    }
    public String getReceiptNumber() {
        return receiptNumber;
    }
    public Instant getPaidAt() {
        return paidAt;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
}
