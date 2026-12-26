package com.tomato.live.support;

import com.tomato.live.entity.FoodOrder;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.service.LocationStore;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class SupportController {

    private final OrderRepository orders;
    private final LocationStore store;
    private final String key;
    private final String model;
    private final RestClient client;

    public SupportController(OrderRepository orders, LocationStore store,
            @Value("${gemini.api-key}") String key,
            @Value("${gemini.model}") String model) {
        this.orders = orders;
        this.store = store;
        this.key = key;
        this.model = model;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    @PostMapping("/api/orders/{id}/ask")
    public Map<String, String> ask(@PathVariable("id") Long id,
            @RequestBody Map<String, String> body, Authentication auth) {
        FoodOrder order = orders.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!auth.getName().equals(String.valueOf(order.getCustomerId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        String question = body.get("question");
        if (question == null || question.isBlank() || question.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Map<String, Object> facts = facts(order);
        try {
            return Map.of("answer", askGemini(question, facts));
        } catch (Exception e) {
            System.out.println("AI failed: " + e.getMessage());
            return Map.of("answer", "Your order status is " + order.getStatus() + ".");
        }
    }

    // the only data the AI can see: this customer's order
    private Map<String, Object> facts(FoodOrder order) {
        Map<String, Object> facts = new HashMap<>();
        facts.put("status", order.getStatus().name());
        facts.put("riderAssigned", order.getRiderId() != null);
        if (order.getStatus() == OrderStatus.PICKED_UP
                && order.getDeliveryLat() != null && order.getDeliveryLng() != null) {
            store.getLocation(order.getRiderId()).ifPresent(l -> {
                double a = Math.pow(Math.sin(Math.toRadians(order.getDeliveryLat() - l.lat()) / 2), 2)
                        + Math.cos(Math.toRadians(l.lat()))
                        * Math.cos(Math.toRadians(order.getDeliveryLat()))
                        * Math.pow(Math.sin(Math.toRadians(order.getDeliveryLng() - l.lng()) / 2), 2);
                double km = 12742 * Math.asin(Math.sqrt(a));
                facts.put("etaMinutes", (int) Math.ceil(km / 20 * 60));
            });
        }
        return facts;
    }

    private String askGemini(String question, Map<String, Object> facts) {
        List<Object> contents = new ArrayList<>();
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", question))));

        Map<?, ?> reply = call(contents);
        for (Object item : (List<?>) reply.get("parts")) {
            Map<?, ?> call = (Map<?, ?>) ((Map<?, ?>) item).get("functionCall");
            if (call != null) {
                Map<String, Object> result = new HashMap<>();
                result.put("name", call.get("name"));
                result.put("response", facts);
                if (call.get("id") != null) result.put("id", call.get("id"));
                contents.add(reply);
                contents.add(Map.of("role", "user",
                        "parts", List.of(Map.of("functionResponse", result))));
                reply = call(contents);
                break;
            }
        }
        for (Object item : (List<?>) reply.get("parts")) {
            Object text = ((Map<?, ?>) item).get("text");
            if (text != null) return text.toString();
        }
        throw new IllegalStateException("No answer");
    }

    private Map<?, ?> call(List<Object> contents) {
        Map<String, Object> request = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text",
                        "You are Tomato's order support. Use get_order_status for order "
                        + "details. Never invent facts. Reply in one or two sentences."))),
                "contents", contents,
                "tools", List.of(Map.of("functionDeclarations", List.of(Map.of(
                        "name", "get_order_status",
                        "description", "Status, rider and ETA of the customer's order")))));

        Map<?, ?> response = client.post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/"
                        + model + ":generateContent")
                .header("x-goog-api-key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(Map.class);
        Map<?, ?> first = (Map<?, ?>) ((List<?>) response.get("candidates")).get(0);
        return (Map<?, ?>) first.get("content");
    }
}