package com.proofbox.dto;

import java.time.LocalDateTime;

public final class ReceiptDtos {

    private ReceiptDtos() {
    }

    public record ReceiptResponse(
        Long id,
        Long productId,
        String fileName,
        String contentType,
        Long fileSize,
        LocalDateTime uploadedAt
    ) {
    }
}
