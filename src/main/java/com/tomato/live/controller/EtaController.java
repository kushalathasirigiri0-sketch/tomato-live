
package com.tomato.live.controller;

import com.tomato.live.entity.FoodOrder;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.service.LocationStore;
import com.tomato.live.service.LocationStore.Location;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class EtaController {

    private final OrderRepository orders;
    private final LocationStore locationStore;

    public EtaController(
            OrderRepository orders,
            LocationStore locationStore) {

        this.orders = orders;
        this.locationStore = locationStore;
    }

    @GetMapping("/api/orders/{id}/eta")
    public Map<String, Object> calculateEta(
            @PathVariable Long id,
            Authentication auth) {

        // Find order
        FoodOrder order = orders.findById(id)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        // Check customer authorization
        boolean isCustomer = auth.getAuthorities().stream()
                .anyMatch(a ->
                    a.getAuthority().equals("ROLE_CUSTOMER"));

        if (!isCustomer ||
                !Long.valueOf(auth.getName()).equals(order.getCustomerId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Access denied");
        }

        // Check rider assignment
        if (order.getRiderId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "No rider assigned yet");
        }

        // Check delivery coordinates
        if (order.getDeliveryLat() == null ||
                order.getDeliveryLng() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delivery coordinates are missing");
        }

        // Get rider's latest location
        Location riderLocation = locationStore
                .getLocation(order.getRiderId())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Rider location is not available"));

        // Calculate distance
        double distance = calculateDistance(
                riderLocation.lat(),
                riderLocation.lng(),
                order.getDeliveryLat(),
                order.getDeliveryLng()
        );

        // Average rider speed
        double averageSpeed = 20.0;

        // Calculate ETA
        int etaMinutes = (int) Math.ceil(
                (distance / averageSpeed) * 60
        );

        return Map.of(
                "orderId", order.getId(),
                "distanceKm", Math.round(distance * 100.0) / 100.0,
                "averageSpeedKmph", averageSpeed,
                "etaMinutes", etaMinutes,
                "estimatedArrival",
                Instant.now().plusSeconds(etaMinutes * 60L).toString()
        );
    }

    // Haversine formula
    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        final int EARTH_RADIUS = 6371;

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return EARTH_RADIUS * c;
    }
}
