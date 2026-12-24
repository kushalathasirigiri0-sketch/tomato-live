package com.tomato.live.controller;

import com.tomato.live.entity.FoodOrder;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.repository.OrderRepository;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OrderStatusController {

    private final OrderRepository orders;

    public OrderStatusController(OrderRepository orders) {
        this.orders = orders;
    }

    @PostMapping("/api/orders/{id}/status")
    @Transactional
    public FoodOrder change(@PathVariable("id") Long id,
            @RequestBody Map<String, OrderStatus> body, Authentication auth) {
        FoodOrder order = orders.findForUpdate(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        OrderStatus now = order.getStatus();
        OrderStatus next = body.get("status");
        if (next == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Long userId = Long.valueOf(auth.getName());
        String role = auth.getAuthorities().iterator().next().getAuthority();

        boolean restaurant = role.equals("ROLE_RESTAURANT")
                && userId.equals(order.getRestaurantId());
        boolean rider = role.equals("ROLE_RIDER")
                && userId.equals(order.getRiderId());
        boolean customer = role.equals("ROLE_CUSTOMER")
                && userId.equals(order.getCustomerId());

        boolean allowed = switch (next) {
            case ACCEPTED -> restaurant && now == OrderStatus.PLACED && order.isPaid();
            case READY -> restaurant && now == OrderStatus.ACCEPTED;
            case PICKED_UP -> rider && now == OrderStatus.READY;
            case DELIVERED -> rider && now == OrderStatus.PICKED_UP;
            case CANCELLED -> (customer && now == OrderStatus.PLACED)
                    || (restaurant && (now == OrderStatus.PLACED
                            || now == OrderStatus.ACCEPTED));
            default -> false;
        };
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        order.setStatus(next);
        return order;
    }
}