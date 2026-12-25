package com.tomato.live.config;

import com.tomato.live.security.JwtFilter;
import com.tomato.live.security.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtService jwt) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/health", "/error", "/api/auth/**",
                        "/api/payments/webhook","/api/eval/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/orders").hasRole("CUSTOMER")
                .anyRequest().authenticated());
        http.addFilterBefore(new JwtFilter(jwt),
                UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}