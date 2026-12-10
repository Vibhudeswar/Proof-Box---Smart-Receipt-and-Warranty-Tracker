package com.proofbox.dto;

import com.proofbox.entity.WarrantyStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 200, message = "Product name must be at most 200 characters")
        String productName,

        @NotBlank(message = "Category is required")
        @Size(max = 100, message = "Category must be at most 100 characters")
        String category,

        @NotBlank(message = "Brand is required")
        @Size(max = 120, message = "Brand must be at most 120 characters")
        String brand,

        @NotNull(message = "Purchase date is required")
        LocalDate purchaseDate,

        @NotNull(message = "Warranty duration in months is required")
        @Min(value = 0, message = "Warranty duration cannot be negative")
        @Max(value = 600, message = "Warranty duration cannot exceed 600 months")
        Integer warrantyMonths,

        @NotNull(message = "Purchase price is required")
        @DecimalMin(value = "0.00", message = "Purchase price cannot be negative")
        BigDecimal purchasePrice
    ) {
    }

    public record ProductResponse(
        Long id,
        String productName,
        String category,
        String brand,
        LocalDate purchaseDate,
        Integer warrantyMonths,
        LocalDate expiryDate,
        BigDecimal purchasePrice,
        WarrantyStatus warrantyStatus,
        long daysRemaining,
        long receiptCount,
        long serviceCount,
        LocalDateTime createdAt
    ) {
    }

    public record ProductDetailResponse(
        ProductResponse product,
        List<ReceiptDtos.ReceiptResponse> receipts,
        List<ServiceHistoryDtos.ServiceHistoryResponse> serviceHistory,
        BigDecimal totalServiceCost
    ) {
    }
}
