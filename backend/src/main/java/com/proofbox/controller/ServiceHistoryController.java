package com.proofbox.controller;

import com.proofbox.dto.ServiceHistoryDtos;
import com.proofbox.entity.User;
import com.proofbox.service.AuthService;
import com.proofbox.service.ServiceHistoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ServiceHistoryController {

    private final ServiceHistoryService serviceHistoryService;
    private final AuthService authService;

    public ServiceHistoryController(
        ServiceHistoryService serviceHistoryService,
        AuthService authService
    ) {
        this.serviceHistoryService = serviceHistoryService;
        this.authService = authService;
    }

    @GetMapping("/service-history")
    public ResponseEntity<List<ServiceHistoryDtos.ServiceHistoryResponse>> getAllServiceHistory(
        Authentication authentication
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(serviceHistoryService.getAllUserServiceHistory(user));
    }

    @GetMapping("/products/{productId}/service-history")
    public ResponseEntity<List<ServiceHistoryDtos.ServiceHistoryResponse>> getProductServiceHistory(
        Authentication authentication,
        @PathVariable Long productId
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(serviceHistoryService.getProductServiceHistory(productId, user));
    }

    @PostMapping("/products/{productId}/service-history")
    public ResponseEntity<ServiceHistoryDtos.ServiceHistoryResponse> addServiceRecord(
        Authentication authentication,
        @PathVariable Long productId,
        @Valid @RequestBody ServiceHistoryDtos.ServiceHistoryRequest request
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(serviceHistoryService.addServiceRecord(productId, request, user));
    }

    @PutMapping("/service-history/{recordId}")
    public ResponseEntity<ServiceHistoryDtos.ServiceHistoryResponse> updateServiceRecord(
        Authentication authentication,
        @PathVariable Long recordId,
        @Valid @RequestBody ServiceHistoryDtos.ServiceHistoryRequest request
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(serviceHistoryService.updateServiceRecord(recordId, request, user));
    }

    @DeleteMapping("/service-history/{recordId}")
    public ResponseEntity<Void> deleteServiceRecord(
        Authentication authentication,
        @PathVariable Long recordId
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        serviceHistoryService.deleteServiceRecord(recordId, user);
        return ResponseEntity.noContent().build();
    }
}
