package com.rikkei.smarthub.delivery.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "incidents", indexes = {
    @Index(name = "idx_incidents_tracking_code", columnList = "tracking_code"),
    @Index(name = "idx_incidents_hub_code", columnList = "hub_code"),
    @Index(name = "idx_incidents_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_code", length = 50, nullable = false)
    private String trackingCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", length = 50, nullable = false)
    private IncidentType incidentType;

    @Column(name = "hub_code", length = 20, nullable = false)
    private String hubCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", length = 20, nullable = false)
    private Severity severity;

    @Column(name = "description", columnDefinition = "TEXT", nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    @Builder.Default
    private IncidentStatus status = IncidentStatus.OPEN;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum IncidentType {
        HONG_HOC, GIAO_TRE, THAT_LAC
    }

    public enum Severity {
        LOW, MEDIUM, CRITICAL
    }

    public enum IncidentStatus {
        OPEN, IN_PROGRESS, RESOLVED
    }
}