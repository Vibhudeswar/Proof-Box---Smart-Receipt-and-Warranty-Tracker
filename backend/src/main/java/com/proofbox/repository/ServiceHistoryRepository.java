package com.proofbox.repository;

import com.proofbox.entity.ServiceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ServiceHistoryRepository extends JpaRepository<ServiceHistory, Long> {

    List<ServiceHistory> findByProductIdOrderByServiceDateDescIdDesc(Long productId);

    List<ServiceHistory> findByProductUserIdOrderByServiceDateDescIdDesc(Long userId);

    Optional<ServiceHistory> findByIdAndProductUserId(Long id, Long userId);

    @Query("SELECT COALESCE(SUM(s.serviceCost), 0) FROM ServiceHistory s WHERE s.product.user.id = :userId")
    BigDecimal sumServiceCostByUserId(@Param("userId") Long userId);
}
