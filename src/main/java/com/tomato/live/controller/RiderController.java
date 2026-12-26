package com.tomato.live.controller;

import com.tomato.live.entity.FoodOrder;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.service.LocationStore;
import com.tomato.live.tracking.TrackingService;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class RiderController {

    private final LocationStore store;
    private final OrderRepository orders;
    private final TrackingService trackingService;

    public RiderController(
            LocationStore store,
            OrderRepository orders,
            TrackingService trackingService) {

        this.store = store;
        this.orders = orders;
        this.trackingService = trackingService;
    }

    @PostMapping("/api/riders/{id}/location")
    public String location(
            @PathVariable("id") Long id,
            @RequestBody Map<String, Double> body,
            Authentication auth) {

        if (!auth.getName().equals(id.toString())
                || !auth.getAuthorities().iterator().next()
                .getAuthority().equals("ROLE_RIDER")) {

            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Double lat = body.get("lat");
        Double lng = body.get("lng");

        if (lat == null || lng == null
                || Math.abs(lat) > 90 || Math.abs(lng) > 180) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        store.save(id, lat, lng);

        List<FoodOrder> riderOrders = orders.findByRiderId(id);

        for (FoodOrder order : riderOrders) {

            trackingService.sendLocation(
                    order.getId(), lat, lng
            );
        }

        return "Location updated and tracking notified";
    }
}