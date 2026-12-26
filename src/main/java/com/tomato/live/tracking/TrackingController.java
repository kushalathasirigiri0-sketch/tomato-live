package com.tomato.live.tracking;

import com.tomato.live.entity.FoodOrder;
import com.tomato.live.repository.OrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class TrackingController {

    private final OrderRepository orders;
    private final TrackingService trackingService;

    public TrackingController(
            OrderRepository orders,
            TrackingService trackingService) {

        this.orders = orders;
        this.trackingService = trackingService;
    }

    @GetMapping(value = "/api/orders/{id}/track",
            produces = org.springframework.http.MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter track(
            @PathVariable("id") Long id,
            Authentication auth) {

        FoodOrder order = orders.findById(id)
                .orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND));

        Long customerId = Long.valueOf(auth.getName());

        if (!customerId.equals(order.getCustomerId())
                || !auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"))) {

            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        return trackingService.subscribe(id);
    }
}