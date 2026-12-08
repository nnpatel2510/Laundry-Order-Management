package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class UserAccount {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "full_name", nullable = false) private String fullName;
    @Column(nullable = false, unique = true) private String email;
    private String phone;
    @Column(name = "password_hash", nullable = false) private String passwordHash;
    @Column(nullable = false) private String role;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    public UserAccount() {}
    public UserAccount(
        String fullName, String email, String phone, String passwordHash, String role) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.role = role;
    }
    public Long getId() {
        return id;
    }
    public String getFullName() {
        return fullName;
    }
    public void setFullName(String v) {
        fullName = v;
    }
    public String getEmail() {
        return email;
    }
    public void setEmail(String v) {
        email = v;
    }
    public String getPhone() {
        return phone;
    }
    public void setPhone(String v) {
        phone = v;
    }
    public String getPasswordHash() {
        return passwordHash;
    }
    public void setPasswordHash(String v) {
        passwordHash = v;
    }
    public String getRole() {
        return role;
    }
    public void setRole(String v) {
        role = v;
    }
    public boolean isActive() {
        return active;
    }
    public void setActive(boolean v) {
        active = v;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
}
