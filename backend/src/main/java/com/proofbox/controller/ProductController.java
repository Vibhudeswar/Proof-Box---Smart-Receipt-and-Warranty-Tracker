package com.proofbox.controller;

import com.proofbox.dto.ProductDtos;
import com.proofbox.entity.User;
import com.proofbox.entity.WarrantyStatus;
import com.proofbox.service.AuthService;
import com.proofbox.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final AuthService authService;

    public ProductController(ProductService productService, AuthService authService) {
        this.productService = productService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<ProductDtos.ProductResponse>> getProducts(
        Authentication authentication,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) WarrantyStatus status
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(productService.getUserProducts(user, category, search, status));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories(Authentication authentication) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(productService.getUserCategories(user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDtos.ProductDetailResponse> getProductDetail(
        Authentication authentication,
        @PathVariable Long id
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(productService.getProductDetails(id, user));
    }

    @PostMapping
    public ResponseEntity<ProductDtos.ProductResponse> createProduct(
        Authentication authentication,
        @Valid @RequestBody ProductDtos.ProductRequest request
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request, user));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductDtos.ProductResponse> updateProduct(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody ProductDtos.ProductRequest request
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(productService.updateProduct(id, request, user));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
        Authentication authentication,
        @PathVariable Long id
    ) {
        User user = authService.getUserByEmail(authentication.getName());
        productService.deleteProduct(id, user);
        return ResponseEntity.noContent().build();
    }
}
