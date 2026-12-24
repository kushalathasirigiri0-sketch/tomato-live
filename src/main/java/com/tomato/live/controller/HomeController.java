package com.tomato.live.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/api/health")
    public String health() {
        return "Tomato live is running fine";
    }

    @GetMapping("/api/me")
    public String me(Authentication auth) {
        return auth.getName() + " " + auth.getAuthorities();
    }
}