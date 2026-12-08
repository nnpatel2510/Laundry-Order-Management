package com.nishantpatel.laundry.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "order_status_history")
public class StatusEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private LaundryOrder order;
    @Column(name = "from_status") private String fromStatus;
    @Column(name = "to_status", nullable = false) private String toStatus;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by")
    private UserAccount changedBy;
    private String note;
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt = Instant.now();
    public StatusEvent() {}
    public StatusEvent(LaundryOrder o, String from, String to, UserAccount by, String note) {
        order = o;
        fromStatus = from;
        toStatus = to;
        changedBy = by;
        this.note = note;
    }
    public Long getId() {
        return id;
    }
    public LaundryOrder getOrder() {
        return order;
    }
    public String getFromStatus() {
        return fromStatus;
    }
    public String getToStatus() {
        return toStatus;
    }
    public UserAccount getChangedBy() {
        return changedBy;
    }
    public String getNote() {
        return note;
    }
    public Instant getChangedAt() {
        return changedAt;
    }
}
