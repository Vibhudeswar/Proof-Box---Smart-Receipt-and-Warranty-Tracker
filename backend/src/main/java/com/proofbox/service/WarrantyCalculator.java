package com.proofbox.service;

import com.proofbox.entity.WarrantyStatus;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class WarrantyCalculator {

    public static final long EXPIRING_SOON_THRESHOLD_DAYS = 30;

    private WarrantyCalculator() {
    }

    public static LocalDate calculateExpiryDate(LocalDate purchaseDate, int warrantyMonths) {
        return purchaseDate.plusMonths(warrantyMonths);
    }

    public static long calculateDaysRemaining(LocalDate expiryDate, LocalDate referenceDate) {
        return ChronoUnit.DAYS.between(referenceDate, expiryDate);
    }

    public static WarrantyStatus determineStatus(LocalDate expiryDate, LocalDate referenceDate) {
        long daysRemaining = calculateDaysRemaining(expiryDate, referenceDate);
        if (daysRemaining < 0) {
            return WarrantyStatus.EXPIRED;
        }
        if (daysRemaining <= EXPIRING_SOON_THRESHOLD_DAYS) {
            return WarrantyStatus.EXPIRING_SOON;
        }
        return WarrantyStatus.ACTIVE;
    }
}
