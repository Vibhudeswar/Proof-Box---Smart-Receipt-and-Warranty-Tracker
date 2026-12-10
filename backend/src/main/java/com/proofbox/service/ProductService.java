package com.proofbox.service;

import com.proofbox.config.AppExceptions;
import com.proofbox.dto.ProductDtos;
import com.proofbox.dto.ReceiptDtos;
import com.proofbox.dto.ServiceHistoryDtos;
import com.proofbox.entity.Product;
import com.proofbox.entity.User;
import com.proofbox.entity.WarrantyStatus;
import com.proofbox.repository.ProductRepository;
import com.proofbox.repository.ReceiptRepository;
import com.proofbox.repository.ServiceHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ReceiptRepository receiptRepository;
    private final ServiceHistoryRepository serviceHistoryRepository;
    private final ReceiptService receiptService;
    private final ServiceHistoryService serviceHistoryService;
    private final NotificationService notificationService;

    public ProductService(
        ProductRepository productRepository,
        ReceiptRepository receiptRepository,
        ServiceHistoryRepository serviceHistoryRepository,
        ReceiptService receiptService,
        ServiceHistoryService serviceHistoryService,
        NotificationService notificationService
    ) {
        this.productRepository = productRepository;
        this.receiptRepository = receiptRepository;
        this.serviceHistoryRepository = serviceHistoryRepository;
        this.receiptService = receiptService;
        this.serviceHistoryService = serviceHistoryService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ProductDtos.ProductResponse createProduct(ProductDtos.ProductRequest request, User user) {
        Product product = new Product();
        product.setUser(user);
        applyRequest(product, request);
        Product saved = productRepository.save(product);
        notificationService.evaluateProductReminder(saved);
        return toResponse(saved);
    }

    @Transactional
    public ProductDtos.ProductResponse updateProduct(Long productId, ProductDtos.ProductRequest request, User user) {
        Product product = findOwnedProduct(productId, user.getId());
        applyRequest(product, request);
        Product saved = productRepository.save(product);
        notificationService.resetAndEvaluateProductReminder(saved);
        return toResponse(saved);
    }

    @Transactional
    public void deleteProduct(Long productId, User user) {
        Product product = findOwnedProduct(productId, user.getId());
        receiptService.deletePhysicalFilesForProduct(product);
        productRepository.delete(product);
    }

    @Transactional(readOnly = true)
    public List<ProductDtos.ProductResponse> getUserProducts(
        User user,
        String category,
        String search,
        WarrantyStatus status
    ) {
        List<Product> products = productRepository.searchUserProducts(
            user.getId(),
            category != null ? category.trim() : null,
            search != null ? search.trim() : null
        );
        return products.stream()
            .map(this::toResponse)
            .filter(p -> status == null || p.warrantyStatus() == status)
            .toList();
    }

    @Transactional(readOnly = true)
    public ProductDtos.ProductDetailResponse getProductDetails(Long productId, User user) {
        Product product = findOwnedProduct(productId, user.getId());
        List<ReceiptDtos.ReceiptResponse> receipts = receiptRepository
            .findByProductIdOrderByUploadedAtDesc(productId)
            .stream()
            .map(receiptService::toResponse)
            .toList();

        List<ServiceHistoryDtos.ServiceHistoryResponse> history = serviceHistoryRepository
            .findByProductIdOrderByServiceDateDescIdDesc(productId)
            .stream()
            .map(serviceHistoryService::toResponse)
            .toList();

        BigDecimal totalServiceCost = history.stream()
            .map(ServiceHistoryDtos.ServiceHistoryResponse::serviceCost)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ProductDtos.ProductDetailResponse(
            toResponse(product),
            receipts,
            history,
            totalServiceCost
        );
    }

    @Transactional(readOnly = true)
    public List<String> getUserCategories(User user) {
        return productRepository.findDistinctCategoriesByUserId(user.getId());
    }

    public Product findOwnedProduct(Long productId, Long userId) {
        return productRepository.findByIdAndUserId(productId, userId)
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Product not found"));
    }

    private void applyRequest(Product product, ProductDtos.ProductRequest request) {
        product.setProductName(request.productName().trim());
        product.setCategory(request.category().trim());
        product.setBrand(request.brand().trim());
        product.setPurchaseDate(request.purchaseDate());
        product.setWarrantyMonths(request.warrantyMonths());
        product.setExpiryDate(WarrantyCalculator.calculateExpiryDate(
            request.purchaseDate(),
            request.warrantyMonths()
        ));
        product.setPurchasePrice(request.purchasePrice());
    }

    public ProductDtos.ProductResponse toResponse(Product product) {
        LocalDate today = LocalDate.now();
        WarrantyStatus status = WarrantyCalculator.determineStatus(product.getExpiryDate(), today);
        long daysRemaining = WarrantyCalculator.calculateDaysRemaining(product.getExpiryDate(), today);
        long receiptCount = receiptRepository.countByProductId(product.getId());
        long serviceCount = product.getServiceHistories() != null ? product.getServiceHistories().size() : 0L;

        return new ProductDtos.ProductResponse(
            product.getId(),
            product.getProductName(),
            product.getCategory(),
            product.getBrand(),
            product.getPurchaseDate(),
            product.getWarrantyMonths(),
            product.getExpiryDate(),
            product.getPurchasePrice(),
            status,
            daysRemaining,
            receiptCount,
            serviceCount,
            product.getCreatedAt()
        );
    }
}
