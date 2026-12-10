package com.proofbox.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ReceiptClassificationDtos {

    private ReceiptClassificationDtos() {
    }

    public record ClassifyRequest(
        String text,
        String fileName
    ) {
    }

    public record ClassificationResponse(
        String productName,
        String brand,
        String category,
        LocalDate purchaseDate,
        Integer warrantyMonths,
        BigDecimal purchasePrice,
        String confidence,
        List<String> detectedFields,
        String extractedTextPreview
    ) {
    }
}
