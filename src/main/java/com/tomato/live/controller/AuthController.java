package com.tomato.live.controller;

import com.tomato.live.dto.RegisterRequest;
import com.tomato.live.entity.*;
import com.tomato.live.security.JwtService;
import java.util.Map;
import com.tomato.live.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AuthController {

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private final JwtService jwt;

    public AuthController(UserRepository users, JwtService jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    @PostMapping("/api/auth/register")
    public String register(@Valid @RequestBody RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (users.findByEmail(request.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        User user = new User();
        user.setEmail(request.email());
        user.setPassword(encoder.encode(request.password()));
        user.setRole(request.role());
        users.save(user);
        return "Registered";
    }
    @PostMapping("/api/auth/login")
    public Map<String, String> login(@RequestBody Map<String, String> body) {
        User user = users.findByEmail(body.get("email")).orElse(null);
        String password = body.get("password");
        if (user == null || password == null
                || !encoder.matches(password, user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return Map.of("token", jwt.createToken(user));
    }
}