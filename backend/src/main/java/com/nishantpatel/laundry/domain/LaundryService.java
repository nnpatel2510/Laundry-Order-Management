package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "services")
public class LaundryService {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true) private String name;
    private String description;
    @Column(nullable = false) private String unit = "item";
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal price;
    @Column(nullable = false) private boolean active = true;
    public LaundryService() {}
    public Long getId() {
        return id;
    }
    public String getName() {
        return name;
    }
    public void setName(String v) {
        name = v;
    }
    public String getDescription() {
        return description;
    }
    public void setDescription(String v) {
        description = v;
    }
    public String getUnit() {
        return unit;
    }
    public void setUnit(String v) {
        unit = v;
    }
    public BigDecimal getPrice() {
        return price;
    }
    public void setPrice(BigDecimal v) {
        price = v;
    }
    public boolean isActive() {
        return active;
    }
    public void setActive(boolean v) {
        active = v;
    }
}
