package com.proofbox;

import com.proofbox.entity.WarrantyStatus;
import com.proofbox.service.WarrantyCalculator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WarrantyCalculatorTest {

    @Test
    void calculatesExpiryDateFromPurchaseDateAndMonths() {
        LocalDate purchaseDate = LocalDate.of(2026, 12, 8);
        LocalDate expiry = WarrantyCalculator.calculateExpiryDate(purchaseDate, 24);
        assertEquals(LocalDate.of(2028, 12, 8), expiry);
    }

    @Test
    void determinesWarrantyStatusesCorrectly() {
        LocalDate today = LocalDate.of(2026, 12, 9);

        assertEquals(WarrantyStatus.ACTIVE, WarrantyCalculator.determineStatus(today.plusDays(31), today));
        assertEquals(WarrantyStatus.EXPIRING_SOON, WarrantyCalculator.determineStatus(today.plusDays(30), today));
        assertEquals(WarrantyStatus.EXPIRING_SOON, WarrantyCalculator.determineStatus(today, today));
        assertEquals(WarrantyStatus.EXPIRED, WarrantyCalculator.determineStatus(today.minusDays(1), today));
    }
}
