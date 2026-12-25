package com.tomato.live.controller;

import com.tomato.live.entity.*;
import com.tomato.live.repository.UserRepository;
import com.tomato.live.security.JwtService;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class EvalController {
    private final UserRepository users;
    private final JwtService jwt;
    private final boolean enabled;

    public EvalController(UserRepository users, JwtService jwt,
            @Value("${EVAL_ENABLED:false}") boolean enabled) {
        this.users = users;
        this.jwt = jwt;
        this.enabled = enabled;
    }

    @PostMapping("/api/eval/actors")
    public Map<String, Object> actors(@RequestBody Map<String, Object> body) {
        if (!enabled) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String password = new BCryptPasswordEncoder().encode(UUID.randomUUID().toString());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("riders", make(Role.RIDER, "riders", body, password));
        result.put("restaurants", make(Role.RESTAURANT, "restaurants", body, password));
        result.put("customers", make(Role.CUSTOMER, "customers", body, password));
        return result;
    }

    private List<Map<String, Object>> make(Role role, String key,
            Map<String, Object> body, String password) {
        int count = ((Number) body.getOrDefault(key, 0)).intValue();
        int capacity = ((Number) body.getOrDefault("rider_capacity", 2)).intValue();
        Map<?, ?> near = (Map<?, ?>) body.get("near");
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            User user = new User();
            user.setEmail(UUID.randomUUID() + "@eval.test");
            user.setPassword(password);
            user.setRole(role);
            if (role == Role.RIDER) user.setCapacity(capacity);
            if (role == Role.RESTAURANT && near != null) {
                user.setLat(((Number) near.get("lat")).doubleValue());
                user.setLng(((Number) near.get("lng")).doubleValue());
            }
            users.save(user);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", user.getId());
            item.put("token", jwt.createToken(user));
            if (role == Role.RIDER) item.put("capacity", capacity);
            list.add(item);
        }
        return list;
    }
}