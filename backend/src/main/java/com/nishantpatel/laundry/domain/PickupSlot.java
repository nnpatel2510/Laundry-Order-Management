package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pickup_slots")
public class PickupSlot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "starts_at", nullable = false) private LocalDateTime startsAt;
    @Column(name = "ends_at", nullable = false) private LocalDateTime endsAt;
    @Column(nullable = false) private int capacity = 20;
    @Column(nullable = false) private boolean active = true;
    public PickupSlot() {}
    public Long getId() {
        return id;
    }
    public LocalDateTime getStartsAt() {
        return startsAt;
    }
    public void setStartsAt(LocalDateTime v) {
        startsAt = v;
    }
    public LocalDateTime getEndsAt() {
        return endsAt;
    }
    public void setEndsAt(LocalDateTime v) {
        endsAt = v;
    }
    public int getCapacity() {
        return capacity;
    }
    public void setCapacity(int v) {
        capacity = v;
    }
    public boolean isActive() {
        return active;
    }
    public void setActive(boolean v) {
        active = v;
    }
}
