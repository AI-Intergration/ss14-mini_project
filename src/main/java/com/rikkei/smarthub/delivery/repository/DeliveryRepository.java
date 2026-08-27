package com.rikkei.smarthub.delivery.repository;

import com.rikkei.smarthub.delivery.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    Optional<Delivery> findByTrackingCode(String trackingCode);

    List<Delivery> findByHubCode(String hubCode);

    List<Delivery> findByStatus(Delivery.DeliveryStatus status);

    List<Delivery> findByHubCodeAndStatus(String hubCode, Delivery.DeliveryStatus status);

    @Query("SELECT d FROM Delivery d WHERE d.hubCode = :hubCode AND d.createdAt >= :since")
    List<Delivery> findByHubCodeAndCreatedAfter(@Param("hubCode") String hubCode, @Param("since") java.time.LocalDateTime since);

    @Query("SELECT COUNT(d) FROM Delivery d WHERE d.hubCode = :hubCode AND d.status = :status")
    long countByHubCodeAndStatus(@Param("hubCode") String hubCode, @Param("status") Delivery.DeliveryStatus status);
}