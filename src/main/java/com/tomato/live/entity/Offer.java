package com.tomato.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "offers")
public class Offer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private Long riderId;
    private String status = "PENDING";
    private Instant expiresAt;

    public Offer() { }
    public Offer(Long orderId, Long riderId) {
        this.orderId = orderId;
        this.riderId = riderId;
        this.expiresAt = Instant.now().plusSeconds(30);
    }
    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getRiderId() { return riderId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
}