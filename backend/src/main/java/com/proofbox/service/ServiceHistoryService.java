package com.proofbox.service;

import com.proofbox.config.AppExceptions;
import com.proofbox.dto.ServiceHistoryDtos;
import com.proofbox.entity.Product;
import com.proofbox.entity.ServiceHistory;
import com.proofbox.entity.User;
import com.proofbox.repository.ProductRepository;
import com.proofbox.repository.ServiceHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ServiceHistoryService {

    private final ServiceHistoryRepository serviceHistoryRepository;
    private final ProductRepository productRepository;

    public ServiceHistoryService(
        ServiceHistoryRepository serviceHistoryRepository,
        ProductRepository productRepository
    ) {
        this.serviceHistoryRepository = serviceHistoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public ServiceHistoryDtos.ServiceHistoryResponse addServiceRecord(
        Long productId,
        ServiceHistoryDtos.ServiceHistoryRequest request,
        User user
    ) {
        Product product = productRepository.findByIdAndUserId(productId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Product not found"));

        ServiceHistory record = new ServiceHistory();
        record.setProduct(product);
        record.setServiceDate(request.serviceDate());
        record.setDescription(request.description().trim());
        record.setServiceCost(request.serviceCost());

        return toResponse(serviceHistoryRepository.save(record));
    }

    @Transactional(readOnly = true)
    public List<ServiceHistoryDtos.ServiceHistoryResponse> getProductServiceHistory(Long productId, User user) {
        productRepository.findByIdAndUserId(productId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Product not found"));

        return serviceHistoryRepository.findByProductIdOrderByServiceDateDescIdDesc(productId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceHistoryDtos.ServiceHistoryResponse> getAllUserServiceHistory(User user) {
        return serviceHistoryRepository.findByProductUserIdOrderByServiceDateDescIdDesc(user.getId())
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public ServiceHistoryDtos.ServiceHistoryResponse updateServiceRecord(
        Long recordId,
        ServiceHistoryDtos.ServiceHistoryRequest request,
        User user
    ) {
        ServiceHistory record = serviceHistoryRepository.findByIdAndProductUserId(recordId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Service record not found"));

        record.setServiceDate(request.serviceDate());
        record.setDescription(request.description().trim());
        record.setServiceCost(request.serviceCost());

        return toResponse(serviceHistoryRepository.save(record));
    }

    @Transactional
    public void deleteServiceRecord(Long recordId, User user) {
        ServiceHistory record = serviceHistoryRepository.findByIdAndProductUserId(recordId, user.getId())
            .orElseThrow(() -> new AppExceptions.ResourceNotFoundException("Service record not found"));
        serviceHistoryRepository.delete(record);
    }

    public ServiceHistoryDtos.ServiceHistoryResponse toResponse(ServiceHistory record) {
        Product product = record.getProduct();
        return new ServiceHistoryDtos.ServiceHistoryResponse(
            record.getId(),
            product.getId(),
            product.getProductName(),
            product.getBrand(),
            record.getServiceDate(),
            record.getDescription(),
            record.getServiceCost(),
            record.getCreatedAt()
        );
    }
}
