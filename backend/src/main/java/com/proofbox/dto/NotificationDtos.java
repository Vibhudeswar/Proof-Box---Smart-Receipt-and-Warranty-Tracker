package com.proofbox.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(
        Long id,
        Long productId,
        String productName,
        String brand,
        LocalDate expiryDate,
        Integer reminderDays,
        String message,
        boolean read,
        LocalDateTime createdAt
    ) {
    }
}
