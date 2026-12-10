package com.proofbox.dto;

import java.math.BigDecimal;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record DashboardResponse(
        long totalProducts,
        long activeWarranties,
        long expiringSoonWarranties,
        long expiredWarranties,
        long unreadNotifications,
        BigDecimal totalPurchaseValue,
        BigDecimal totalServiceCost,
        List<ProductDtos.ProductResponse> recentlyAddedProducts,
        List<ProductDtos.ProductResponse> expiringProducts,
        List<NotificationDtos.NotificationResponse> upcomingReminders,
        List<ServiceHistoryDtos.ServiceHistoryResponse> recentServiceHistory
    ) {
    }
}
