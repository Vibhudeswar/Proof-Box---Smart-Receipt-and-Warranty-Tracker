package com.proofbox.repository;

import com.proofbox.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Product> findByIdAndUserId(Long id, Long userId);

    @Query("""
        SELECT p FROM Product p
        WHERE p.user.id = :userId
          AND (:category IS NULL OR :category = '' OR LOWER(p.category) = LOWER(:category))
          AND (:search IS NULL OR :search = ''
               OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(p.category) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY p.createdAt DESC
    """)
    List<Product> searchUserProducts(
        @Param("userId") Long userId,
        @Param("category") String category,
        @Param("search") String search
    );

    @Query("SELECT DISTINCT p.category FROM Product p WHERE p.user.id = :userId ORDER BY p.category ASC")
    List<String> findDistinctCategoriesByUserId(@Param("userId") Long userId);

    List<Product> findByExpiryDateBetween(LocalDate start, LocalDate end);
}
