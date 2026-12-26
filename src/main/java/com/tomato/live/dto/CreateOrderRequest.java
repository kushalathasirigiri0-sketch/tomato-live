
package com.tomato.live.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateOrderRequest(

        @NotNull
        Long restaurantId,

        @NotNull
        @Positive
        BigDecimal total,

        @NotNull
        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        Double deliveryLat,

        @NotNull
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        Double deliveryLng

) {
}
