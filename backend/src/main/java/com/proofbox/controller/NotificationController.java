package com.proofbox.controller;

import com.proofbox.dto.NotificationDtos;
import com.proofbox.entity.User;
import com.proofbox.service.AuthService;
import com.proofbox.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final AuthService authService;

    public NotificationController(NotificationService notificationService, AuthService authService) {
        this.notificationService = notificationService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationDtos.NotificationResponse>> getNotifications(Authentication authentication) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(notificationService.getUserNotifications(user));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationDtos.NotificationResponse> markAsRead(
        Authentication authentication,
        @PathVariable Long id
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(notificationService.markAsRead(id, user));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead(Authentication authentication) {
        User user = authService.getUserByEmail(authentication.getName());
        int updated = notificationService.markAllAsRead(user);
        return ResponseEntity.ok(Map.of("updatedCount", updated));
    }
}
