package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "invoices")
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", unique = true)
    private LaundryOrder order;
    @Column(name = "invoice_number", nullable = false, unique = true) private String invoiceNumber;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal subtotal;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal tax;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal total;
    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt = Instant.now();
    public Invoice() {}
    public Invoice(LaundryOrder o, String n, BigDecimal s, BigDecimal t, BigDecimal total) {
        order = o;
        invoiceNumber = n;
        subtotal = s;
        tax = t;
        this.total = total;
    }
    public Long getId() {
        return id;
    }
    public LaundryOrder getOrder() {
        return order;
    }
    public String getInvoiceNumber() {
        return invoiceNumber;
    }
    public BigDecimal getSubtotal() {
        return subtotal;
    }
    public BigDecimal getTax() {
        return tax;
    }
    public BigDecimal getTotal() {
        return total;
    }
    public Instant getIssuedAt() {
        return issuedAt;
    }
}
