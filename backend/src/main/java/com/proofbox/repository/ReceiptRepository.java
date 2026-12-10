package com.proofbox.repository;

import com.proofbox.entity.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    List<Receipt> findByProductIdOrderByUploadedAtDesc(Long productId);

    Optional<Receipt> findByIdAndProductUserId(Long id, Long userId);

    long countByProductId(Long productId);
}
