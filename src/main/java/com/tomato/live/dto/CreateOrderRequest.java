package com.tomato.live.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateOrderRequest(
        @NotNull Long restaurantId,
        @NotNull @Positive BigDecimal total) {
}