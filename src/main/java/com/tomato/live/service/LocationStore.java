package com.tomato.live.service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class LocationStore {

    public record Location(double lat, double lng, Instant at) { }

    private final Map<Long, Location> riders = new ConcurrentHashMap<>();

    public void save(Long riderId, double lat, double lng) {
        riders.put(riderId, new Location(lat, lng, Instant.now()));
    }

    // online riders within the radius, nearest first
    public List<Long> nearest(double lat, double lng, double radiusKm) {
        Instant limit = Instant.now().minusSeconds(60);
        return riders.entrySet().stream()
                .filter(e -> e.getValue().at().isAfter(limit))
                .map(e -> Map.entry(e.getKey(), km(lat, lng, e.getValue())))
                .filter(e -> e.getValue() <= radiusKm)
                .sorted(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .toList();
    }

    private double km(double lat, double lng, Location l) {
        double a = Math.pow(Math.sin(Math.toRadians(l.lat() - lat) / 2), 2)
                + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(l.lat()))
                * Math.pow(Math.sin(Math.toRadians(l.lng() - lng) / 2), 2);
        return 12742 * Math.asin(Math.sqrt(a));
    }

    // Get the latest location of a particular rider
    public Optional<Location> getLocation(Long riderId) {

        Location location = riders.get(riderId);

        if (location == null) {
            return Optional.empty();
        }

        // Check whether rider location is fresh (within 60 seconds)
        Instant limit = Instant.now().minusSeconds(60);

        if (location.at().isBefore(limit)) {
            return Optional.empty();
        }

        return Optional.of(location);
    }

}