package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private LaundryOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id")
    private LaundryService service;
    @Column(name = "service_name", nullable = false) private String serviceName;
    @Column(name = "garment_type", nullable = false) private String garmentType;
    @Column(nullable = false) private int quantity;
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;
    public OrderItem() {}
    public Long getId() {
        return id;
    }
    public LaundryOrder getOrder() {
        return order;
    }
    public void setOrder(LaundryOrder v) {
        order = v;
    }
    public LaundryService getService() {
        return service;
    }
    public void setService(LaundryService v) {
        service = v;
    }
    public String getServiceName() {
        return serviceName;
    }
    public void setServiceName(String v) {
        serviceName = v;
    }
    public String getGarmentType() {
        return garmentType;
    }
    public void setGarmentType(String v) {
        garmentType = v;
    }
    public int getQuantity() {
        return quantity;
    }
    public void setQuantity(int v) {
        quantity = v;
    }
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
    public void setUnitPrice(BigDecimal v) {
        unitPrice = v;
    }
}
