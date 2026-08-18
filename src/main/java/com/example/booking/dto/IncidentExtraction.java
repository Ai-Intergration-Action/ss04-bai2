package com.example.booking.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Immutable Java Record representing raw extracted incident data from LLM via BeanOutputConverter.
 * Serves as an unmanaged Data Transfer Object (DTO) in defensive programming paradigm.
 */
public record IncidentExtraction(
        String driverName,
        String driverPhone,
        String licensePlate,
        String incidentType,
        String severity,
        String location,
        String description,
        LocalDate incidentDate,
        BigDecimal estimatedCost,
        Boolean requiresRescue
) {
    /**
     * Compact constructor with basic defensive normalization.
     */
    public IncidentExtraction {
        driverName = driverName != null ? driverName.trim() : null;
        driverPhone = driverPhone != null ? driverPhone.trim() : null;
        licensePlate = licensePlate != null ? licensePlate.trim().toUpperCase() : null;
        incidentType = incidentType != null ? incidentType.trim().toUpperCase() : null;
        severity = severity != null ? severity.trim().toUpperCase() : null;
        location = location != null ? location.trim() : null;
        description = description != null ? description.trim() : null;
    }
}
