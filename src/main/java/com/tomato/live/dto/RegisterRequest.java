package com.tomato.live.dto;

import com.tomato.live.entity.Role;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6) String password,
        @NotNull Role role) {
}