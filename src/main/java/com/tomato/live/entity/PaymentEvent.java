package com.tomato.live.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "payment_events")
public class PaymentEvent {

    @Id
    private String eventId;

    public PaymentEvent() { }

    public PaymentEvent(String eventId) { this.eventId = eventId; }
}