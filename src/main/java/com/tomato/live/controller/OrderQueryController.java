package com.tomato.live.controller;

import com.tomato.live.entity.FoodOrder;
import com.tomato.live.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OrderQueryController {

    private final OrderRepository orders;

    public OrderQueryController(OrderRepository orders) {
        this.orders = orders;
    }

    @GetMapping("/api/orders/{id}")
    public FoodOrder get(@PathVariable("id") Long id, Authentication auth) {
        FoodOrder order = orders.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Long user = Long.valueOf(auth.getName());
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!admin && !user.equals(order.getCustomerId())
                && !user.equals(order.getRestaurantId())
                && !user.equals(order.getRiderId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return order;
    }
}