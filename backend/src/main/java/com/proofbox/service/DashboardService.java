package com.proofbox.service;

import com.proofbox.dto.DashboardDtos;
import com.proofbox.dto.NotificationDtos;
import com.proofbox.dto.ProductDtos;
import com.proofbox.dto.ServiceHistoryDtos;
import com.proofbox.entity.User;
import com.proofbox.entity.WarrantyStatus;
import com.proofbox.repository.ServiceHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private final ProductService productService;
    private final NotificationService notificationService;
    private final ServiceHistoryService serviceHistoryService;
    private final ServiceHistoryRepository serviceHistoryRepository;

    public DashboardService(
        ProductService productService,
        NotificationService notificationService,
        ServiceHistoryService serviceHistoryService,
        ServiceHistoryRepository serviceHistoryRepository
    ) {
        this.productService = productService;
        this.notificationService = notificationService;
        this.serviceHistoryService = serviceHistoryService;
        this.serviceHistoryRepository = serviceHistoryRepository;
    }

    @Transactional
    public DashboardDtos.DashboardResponse getDashboard(User user) {
        notificationService.evaluateUserReminders(user.getId());

        List<ProductDtos.ProductResponse> allProducts = productService.getUserProducts(user, null, null, null);

        long activeCount = allProducts.stream()
            .filter(p -> p.warrantyStatus() == WarrantyStatus.ACTIVE)
            .count();
        long expiringSoonCount = allProducts.stream()
            .filter(p -> p.warrantyStatus() == WarrantyStatus.EXPIRING_SOON)
            .count();
        long expiredCount = allProducts.stream()
            .filter(p -> p.warrantyStatus() == WarrantyStatus.EXPIRED)
            .count();

        BigDecimal totalPurchaseValue = allProducts.stream()
            .map(ProductDtos.ProductResponse::purchasePrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalServiceCost = serviceHistoryRepository.sumServiceCostByUserId(user.getId());

        List<ProductDtos.ProductResponse> recentlyAdded = allProducts.stream()
            .limit(5)
            .toList();

        List<ProductDtos.ProductResponse> expiringProducts = allProducts.stream()
            .filter(p -> p.warrantyStatus() == WarrantyStatus.EXPIRING_SOON)
            .sorted(Comparator.comparingLong(ProductDtos.ProductResponse::daysRemaining))
            .limit(5)
            .toList();

        List<NotificationDtos.NotificationResponse> reminders = notificationService
            .getUserNotifications(user)
            .stream()
            .limit(6)
            .toList();

        long unreadCount = notificationService.getUnreadCount(user);

        List<ServiceHistoryDtos.ServiceHistoryResponse> recentServices = serviceHistoryService
            .getAllUserServiceHistory(user)
            .stream()
            .limit(5)
            .toList();

        return new DashboardDtos.DashboardResponse(
            allProducts.size(),
            activeCount,
            expiringSoonCount,
            expiredCount,
            unreadCount,
            totalPurchaseValue,
            totalServiceCost,
            recentlyAdded,
            expiringProducts,
            reminders,
            recentServices
        );
    }
}
