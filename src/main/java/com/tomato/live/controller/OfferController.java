package com.tomato.live.controller;

import com.tomato.live.entity.*;
import com.tomato.live.repository.*;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OfferController {
    private final OrderRepository orders;
    private final OfferRepository offers;
    private final UserRepository users;

    public OfferController(OrderRepository orders, OfferRepository offers, UserRepository users) {
        this.orders = orders;
        this.offers = offers;
        this.users = users;
    }

    @GetMapping("/api/riders/{id}/offers")
    public Map<String, Object> list(@PathVariable("id") Long id, Authentication auth) {
        check(id, auth);
        var list = offers.findByRiderIdAndStatusAndExpiresAtAfter(id, "PENDING", Instant.now())
                .stream()
                .map(o -> Map.of("offer_id", o.getId(), "order_id", o.getOrderId()))
                .toList();
        return Map.of("offers", list);
    }

    @PostMapping("/api/riders/{id}/offers/{offerId}/accept")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FoodOrder accept(@PathVariable("id") Long id,
            @PathVariable("offerId") Long offerId, Authentication auth) {
        check(id, auth);
        User rider = users.findForUpdate(id).orElseThrow();   // lock the rider
        Offer offer = offers.findById(offerId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        FoodOrder order = orders.findForUpdate(offer.getOrderId()).orElseThrow();
        long load = orders.countByRiderIdAndStatusIn(id,
                List.of(OrderStatus.READY, OrderStatus.PICKED_UP));
        if (!offer.getRiderId().equals(id) || !offer.getStatus().equals("PENDING")
                || offer.getExpiresAt().isBefore(Instant.now())
                || order.getRiderId() != null || order.getStatus() != OrderStatus.READY
                || load >= rider.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        order.setRiderId(id);
        offer.setStatus("ACCEPTED");
        return order;
    }

    private void check(Long id, Authentication auth) {
        if (!auth.getName().equals(id.toString()) || !auth.getAuthorities()
                .iterator().next().getAuthority().equals("ROLE_RIDER")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}