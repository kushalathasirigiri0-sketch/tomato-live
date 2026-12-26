package com.tomato.live.tracking;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class TrackingService {

    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> connections =
            new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long orderId) {

        SseEmitter emitter = new SseEmitter(0L);

        connections.computeIfAbsent(
                orderId, key -> new CopyOnWriteArrayList<>()
        ).add(emitter);

        emitter.onCompletion(() -> remove(orderId, emitter));
        emitter.onTimeout(() -> remove(orderId, emitter));
        emitter.onError(error -> remove(orderId, emitter));

        try {
            emitter.send(
                SseEmitter.event()
                    .name("connected")
                    .data("Connected to order tracking")
            );
        } catch (IOException e) {
            remove(orderId, emitter);
        }

        return emitter;
    }

    public void sendLocation(Long orderId, double lat, double lng) {

        var emitters = connections.get(orderId);

        if (emitters == null) {
            return;
        }

        Map<String, Object> location = Map.of(
                "orderId", orderId,
                "lat", lat,
                "lng", lng,
                "updatedAt", System.currentTimeMillis()
        );

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(
                    SseEmitter.event()
                        .name("location")
                        .data(location)
                );
            } catch (IOException e) {
                remove(orderId, emitter);
            }
        }
    }

    private void remove(Long orderId, SseEmitter emitter) {

        var emitters = connections.get(orderId);

        if (emitters != null) {
            emitters.remove(emitter);

            if (emitters.isEmpty()) {
                connections.remove(orderId, emitters);
            }
        }
    }
}