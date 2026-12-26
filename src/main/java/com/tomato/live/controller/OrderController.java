
package com.tomato.live.controller;

import com.tomato.live.dto.CreateOrderRequest;
import com.tomato.live.entity.FoodOrder;
import com.tomato.live.repository.OrderRepository;

import jakarta.validation.Valid;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OrderController {

    private final OrderRepository orders;

    public OrderController(OrderRepository orders) {
        this.orders = orders;
    }

    @PostMapping("/api/orders")
    public FoodOrder create(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") String key,
            Authentication auth) {

        Long customerId = Long.valueOf(auth.getName());

        FoodOrder old = orders.findByIdempotencyKey(key).orElse(null);

        if (old == null) {

            FoodOrder order = new FoodOrder();

            order.setCustomerId(customerId);
            order.setRestaurantId(request.restaurantId());
            order.setTotal(request.total());

            // Save customer delivery coordinates
            order.setDeliveryLat(request.deliveryLat());
            order.setDeliveryLng(request.deliveryLng());

            order.setIdempotencyKey(key);

            try {
                return orders.save(order);

            } catch (DataIntegrityViolationException e) {

                // Same key saved at the same moment
                old = orders.findByIdempotencyKey(key).orElseThrow(() -> e);
            }
        }

        if (!old.getCustomerId().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }

        return old;
    }
}
