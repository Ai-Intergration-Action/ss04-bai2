package com.example.booking.entity;

import com.example.booking.dto.IncidentExtraction;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * JPA Entity representing a validated and persisted logistics incident report.
 * Managed by Hibernate Persistence Context with complete encapsulation.
 */
@Entity
@Table(name = "incident_reports", indexes = {
        @Index(name = "idx_incident_code", columnList = "incident_code", unique = true),
        @Index(name = "idx_license_plate", columnList = "license_plate"),
        @Index(name = "idx_incident_date", columnList = "incident_date")
})
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA requires no-args constructor
@AllArgsConstructor
@Builder
@ToString
public class IncidentReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_code", nullable = false, unique = true, length = 64)
    private String incidentCode;

    @Column(name = "driver_name", nullable = false, length = 100)
    private String driverName;

    @Column(name = "driver_phone", nullable = false, length = 20)
    private String driverPhone;

    @Column(name = "license_plate", nullable = false, length = 20)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false, length = 30)
    private IncidentType incidentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private IncidentSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private IncidentStatus status;

    @Column(name = "location", nullable = false, length = 255)
    private String location;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(name = "estimated_cost", precision = 15, scale = 2)
    private BigDecimal estimatedCost;

    @Column(name = "requires_rescue", nullable = false)
    private Boolean requiresRescue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = IncidentStatus.REPORTED;
        }
        if (this.requiresRescue == null) {
            this.requiresRescue = false;
        }
        if (this.estimatedCost == null) {
            this.estimatedCost = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Defensive mapping factory method to transform an unmanaged IncidentExtraction DTO into a valid JPA Entity.
     * 
     * @param extraction Validated extraction DTO
     * @param generatedIncidentCode Unique incident tracking code
     * @return Managed-ready IncidentReport JPA Entity
     */
    public static IncidentReport fromExtraction(IncidentExtraction extraction, String generatedIncidentCode) {
        if (extraction == null) {
            throw new IllegalArgumentException("Extraction DTO cannot be null when mapping to IncidentReport entity");
        }

        return IncidentReport.builder()
                .incidentCode(generatedIncidentCode)
                .driverName(extraction.driverName())
                .driverPhone(extraction.driverPhone())
                .licensePlate(extraction.licensePlate())
                .incidentType(IncidentType.fromStringSafely(extraction.incidentType()))
                .severity(IncidentSeverity.fromStringSafely(extraction.severity()))
                .status(IncidentStatus.REPORTED)
                .location(extraction.location())
                .description(extraction.description() != null ? extraction.description() : "No detailed description provided")
                .incidentDate(extraction.incidentDate() != null ? extraction.incidentDate() : LocalDate.now())
                .estimatedCost(extraction.estimatedCost() != null ? extraction.estimatedCost() : BigDecimal.ZERO)
                .requiresRescue(Boolean.TRUE.equals(extraction.requiresRescue()))
                .build();
    }
}
