package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "addresses")
public class CustomerAddress {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private UserAccount customer;
    @Column(nullable = false) private String label;
    @Column(name = "line1", nullable = false) private String line1;
    @Column(name = "line2") private String line2;
    @Column(nullable = false) private String city;
    @Column(name = "postal_code", nullable = false) private String postalCode;
    private String instructions;
    public CustomerAddress() {}
    public Long getId() {
        return id;
    }
    public UserAccount getCustomer() {
        return customer;
    }
    public void setCustomer(UserAccount v) {
        customer = v;
    }
    public String getLabel() {
        return label;
    }
    public void setLabel(String v) {
        label = v;
    }
    public String getLine1() {
        return line1;
    }
    public void setLine1(String v) {
        line1 = v;
    }
    public String getLine2() {
        return line2;
    }
    public void setLine2(String v) {
        line2 = v;
    }
    public String getCity() {
        return city;
    }
    public void setCity(String v) {
        city = v;
    }
    public String getPostalCode() {
        return postalCode;
    }
    public void setPostalCode(String v) {
        postalCode = v;
    }
    public String getInstructions() {
        return instructions;
    }
    public void setInstructions(String v) {
        instructions = v;
    }
}
