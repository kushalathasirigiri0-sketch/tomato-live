package com.tomato.live.controller;

import com.tomato.live.entity.*;
import com.tomato.live.repository.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class PaymentController {

    private final OrderRepository orders;
    private final PaymentEventRepository events;
    private final String secret;

    public PaymentController(OrderRepository orders, PaymentEventRepository events,
            @Value("${payment.webhook.secret}") String secret) {
        this.orders = orders;
        this.events = events;
        this.secret = secret;
    }

    @PostMapping("/api/payments/webhook")
    @Transactional
    public String webhook(@RequestBody String body,
            @RequestHeader(value = "X-Signature", defaultValue = "") String header)
            throws GeneralSecurityException {
        verify(body, header);

        Map<String, Object> event = JsonParserFactory.getJsonParser().parseMap(body);
        Map<?, ?> data = (Map<?, ?>) event.get("data");
        if (!"payment.succeeded".equals(event.get("type"))
                || event.get("id") == null || data == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        String eventId = event.get("id").toString();
        Long orderId = Long.valueOf(String.valueOf(data.get("order_id")));
        BigDecimal amount = new BigDecimal(String.valueOf(data.get("amount")));

        FoodOrder order = orders.findForUpdate(orderId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (events.existsById(eventId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        if (order.getStatus() != OrderStatus.PLACED
                || order.getTotal().compareTo(amount) != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        events.save(new PaymentEvent(eventId));
        order.setPaid(true);
        return "OK";
    }

    private void verify(String body, String header) throws GeneralSecurityException {
        String t = "", v1 = "";
        for (String part : header.split(",")) {
            if (part.startsWith("t=")) t = part.substring(2);
            if (part.startsWith("v1=")) v1 = part.substring(3);
        }
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String expected = HexFormat.of().formatHex(
                mac.doFinal((t + "." + body).getBytes(StandardCharsets.UTF_8)));
        if (!MessageDigest.isEqual(expected.getBytes(), v1.getBytes())
                || Math.abs(System.currentTimeMillis() / 1000 - Long.parseLong(t)) > 300) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }
}