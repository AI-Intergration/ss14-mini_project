package com.rikkei.smarthub.delivery.repository;

import com.rikkei.smarthub.delivery.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncidentRepository extends JpaRepository<Incident, Long> {

    List<Incident> findByTrackingCode(String trackingCode);

    List<Incident> findByHubCode(String hubCode);

    List<Incident> findByStatus(Incident.IncidentStatus status);

    List<Incident> findByIncidentType(Incident.IncidentType incidentType);

    @Query("SELECT i FROM Incident i WHERE i.hubCode = :hubCode AND i.createdAt >= :since")
    List<Incident> findByHubCodeAndCreatedAfter(@Param("hubCode") String hubCode, @Param("since") java.time.LocalDateTime since);

    @Query("SELECT COUNT(i) FROM Incident i WHERE i.hubCode = :hubCode AND i.incidentType = :type")
    long countByHubCodeAndIncidentType(@Param("hubCode") String hubCode, @Param("type") Incident.IncidentType type);
}