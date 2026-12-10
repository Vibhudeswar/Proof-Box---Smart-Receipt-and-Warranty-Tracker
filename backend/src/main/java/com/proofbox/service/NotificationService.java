package com.proofbox.service;

import com.proofbox.config.AppExceptions;
import com.proofbox.dto.NotificationDtos;
import com.proofbox.entity.Notification;
import com.proofbox.entity.Product;
import com.proofbox.entity.User;
import com.proofbox.repository.NotificationRepository;
import com.proofbox.repository.ProductRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ProductRepository productRepository;
    private Clock clock = Clock.systemDefaultZone();

    public NotificationService(
        NotificationRepository notificationRepository,
        ProductRepository productRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.productRepository = productRepository;
    }

    void setClock(Clock clock) {
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional
    public void generateDailyExpiryReminders() {
        LocalDate today = LocalDate.now(clock);
        LocalDate maxWindow = today.plusDays(30);
        List<Product> expiringProducts = productRepository.findByExpiryDateBetween(today, maxWindow);
        for (Product product : expiringProducts) {
            evaluateProductReminder(product, today);
        }
    }

    @Transactional
    public void evaluateUserReminders(Long userId) {
        LocalDate today = LocalDate.now(clock);
        List<Product> userProducts = productRepository.findByUserIdOrderByCreatedAtDesc(userId);
        for (Product product : userProducts) {
            evaluateProductReminder(product, today);
        }
    }

    @Transactional
    public void evaluateProductReminder(Product product) {
        evaluateProductReminder(product, LocalDate.now(clock));
    }

    @Transactional
    public void resetAndEvaluateProductReminder(Product product) {
        notificationRepository.deleteByProductId(product.getId());
        notificationRepository.flush();
        evaluateProductReminder(product, LocalDate.now(clock));
    }

    private void evaluateProductReminder(Product product, LocalDate today) {
        long daysRemaining = WarrantyCalculator.calculateDaysRemaining(product.getExpiryDate(), today);
        if (daysRemaining < 0 || daysRemaining > 30) {
            return;
        }

        int reminderTier;
        if (daysRemaining <= 7) {
            reminderTier = 7;
        } else if (daysRemaining <= 15) {
            reminderTier = 15;
        } else {
            reminderTier = 30;
        }

        if (notificationRepository.existsByProductIdAndReminderDays(product.getId(), reminderTier)) {
            return;
        }

        String timeLabel = daysRemaining == 0
            ? "expires today"
            : daysRemaining == 1
                ? "expires in 1 day"
                : "expires in " + daysRemaining + " days";

        Notification notification = new Notification();
        notification.setUser(product.getUser());
        notification.setProduct(product);
        notification.setReminderDays(reminderTier);
        notification.setMessage(
            String.format(
                "%s (%s) warranty %s on %s (%d-day reminder).",
                product.getProductName(),
                product.getBrand(),
                timeLabel,
                product.getExpiryDate(),
                reminderTier
            )
        );
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Transactional
    public List<NotificationDtos.NotificationResponse> getUserNotifications(User user) {
        evaluateUserReminders(user.getId());
        return notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(user.getId())
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public NotificationDtos.NotificationResponse markAsRead(Long notificationId, User user) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Notification not found"));
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllAsRead(User user) {
        return notificationRepository.markAllAsReadByUserId(user.getId());
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(User user) {
        return notificationRepository.countByUserIdAndReadFalse(user.getId());
    }

    public NotificationDtos.NotificationResponse toResponse(Notification n) {
        Product product = n.getProduct();
        return new NotificationDtos.NotificationResponse(
            n.getId(),
            product.getId(),
            product.getProductName(),
            product.getBrand(),
            product.getExpiryDate(),
            n.getReminderDays(),
            n.getMessage(),
            n.isRead(),
            n.getCreatedAt()
        );
    }
}
