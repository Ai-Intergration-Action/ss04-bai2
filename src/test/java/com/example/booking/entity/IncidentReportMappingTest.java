package com.example.booking.entity;

import com.example.booking.dto.IncidentExtraction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class IncidentReportMappingTest {

    @Test
    @DisplayName("Should correctly map valid IncidentExtraction DTO to IncidentReport JPA Entity")
    void fromExtraction_ValidDto_Success() {
        IncidentExtraction extraction = new IncidentExtraction(
                "Le Van Cuong",
                "0909123456",
                "60A-888.88",
                "CARGO_DAMAGE",
                "MEDIUM",
                "Kho Song Than, Binh Duong",
                "Hang hoa bi rach bao bi trong qua trinh boc do",
                LocalDate.of(2026, 8, 18),
                BigDecimal.valueOf(2500000),
                false
        );

        String incidentCode = "INC-20260818-ABC123";
        IncidentReport entity = IncidentReport.fromExtraction(extraction, incidentCode);

        assertNotNull(entity);
        assertEquals(incidentCode, entity.getIncidentCode());
        assertEquals("Le Van Cuong", entity.getDriverName());
        assertEquals("0909123456", entity.getDriverPhone());
        assertEquals("60A-888.88", entity.getLicensePlate());
        assertEquals(IncidentType.CARGO_DAMAGE, entity.getIncidentType());
        assertEquals(IncidentSeverity.MEDIUM, entity.getSeverity());
        assertEquals(IncidentStatus.REPORTED, entity.getStatus());
        assertEquals("Kho Song Than, Binh Duong", entity.getLocation());
        assertEquals(BigDecimal.valueOf(2500000), entity.getEstimatedCost());
        assertFalse(entity.getRequiresRescue());
    }

    @Test
    @DisplayName("Should safely fallback unmapped enum values without throwing runtime crash")
    void fromExtraction_UnknownEnumString_SafelyFallbacks() {
        IncidentExtraction extraction = new IncidentExtraction(
                "Nguyen Van X",
                "0901112233",
                "51D-999.99",
                "UNKNOWN_RANDOM_TYPE", // Not in enum
                "SUPER_EXTREME", // Not in enum
                "Quan 1, TP.HCM",
                null,
                null,
                null,
                null
        );

        IncidentReport entity = IncidentReport.fromExtraction(extraction, "INC-TEST-001");

        assertNotNull(entity);
        assertEquals(IncidentType.OTHER, entity.getIncidentType()); // Fallback to OTHER
        assertEquals(IncidentSeverity.MEDIUM, entity.getSeverity()); // Fallback to MEDIUM
        assertEquals(BigDecimal.ZERO, entity.getEstimatedCost()); // Safe default
        assertFalse(entity.getRequiresRescue()); // Safe default
        assertNotNull(entity.getDescription());
    }
}
