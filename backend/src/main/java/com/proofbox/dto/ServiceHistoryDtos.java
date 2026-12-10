package com.proofbox.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ServiceHistoryDtos {

    private ServiceHistoryDtos() {
    }

    public record ServiceHistoryRequest(
        @NotNull(message = "Service date is required")
        LocalDate serviceDate,

        @NotBlank(message = "Repair description is required")
        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description,

        @NotNull(message = "Service cost is required")
        @DecimalMin(value = "0.00", message = "Service cost cannot be negative")
        BigDecimal serviceCost
    ) {
    }

    public record ServiceHistoryResponse(
        Long id,
        Long productId,
        String productName,
        String brand,
        LocalDate serviceDate,
        String description,
        BigDecimal serviceCost,
        LocalDateTime createdAt
    ) {
    }
}
