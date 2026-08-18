package com.example.booking.validation;

import com.example.booking.dto.IncidentExtraction;
import com.example.booking.exception.IncidentValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DefensiveIncidentValidatorTest {

    private DefensiveIncidentValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DefensiveIncidentValidator();
    }

    @Test
    @DisplayName("Valid extraction should pass defensive validation without throwing exceptions")
    void validateOrThrow_ValidData_Success() {
        IncidentExtraction validExtraction = new IncidentExtraction(
                "Nguyen Van Hung",
                "0912345678",
                "51C-123.45",
                "ENGINE_BREAKDOWN",
                "HIGH",
                "Km 45, Cao toc Long Thanh - Dau Giay",
                "Xe bi hong dong co giua duong, khong the tiep tuc di chuyen.",
                LocalDate.now(),
                BigDecimal.valueOf(5000000),
                true
        );

        assertDoesNotThrow(() -> validator.validateOrThrow(validExtraction));
    }

    @Test
    @DisplayName("Invalid phone number and license plate should accumulate errors in IncidentValidationException")
    void validateOrThrow_InvalidPhoneAndLicensePlate_ThrowsException() {
        IncidentExtraction invalidExtraction = new IncidentExtraction(
                "H", // Name too short (<2 chars)
                "12345", // Invalid phone format
                "INVALID_PLATE_FORMAT", // Invalid plate format
                "ENGINE_BREAKDOWN",
                "HIGH",
                "Cao toc",
                "Mo ta",
                LocalDate.now(),
                BigDecimal.valueOf(1000000),
                false
        );

        IncidentValidationException exception = assertThrows(
                IncidentValidationException.class,
                () -> validator.validateOrThrow(invalidExtraction)
        );

        assertNotNull(exception.getErrorMessages());
        assertTrue(exception.getErrorMessages().size() >= 3);
        assertTrue(exception.getErrorMessages().stream().anyMatch(e -> e.contains("driverName")));
        assertTrue(exception.getErrorMessages().stream().anyMatch(e -> e.contains("driverPhone")));
        assertTrue(exception.getErrorMessages().stream().anyMatch(e -> e.contains("licensePlate")));
    }

    @Test
    @DisplayName("Future incident date and negative estimated cost should trigger defensive validation failure")
    void validateOrThrow_FutureDateAndNegativeCost_ThrowsException() {
        IncidentExtraction invalidExtraction = new IncidentExtraction(
                "Tran Van B",
                "0987654321",
                "29A-999.99",
                "TRAFFIC_ACCIDENT",
                "CRITICAL",
                "Ha Noi",
                "Va cham",
                LocalDate.now().plusDays(10), // Future date
                BigDecimal.valueOf(-500000), // Negative cost
                true
        );

        IncidentValidationException exception = assertThrows(
                IncidentValidationException.class,
                () -> validator.validateOrThrow(invalidExtraction)
        );

        assertTrue(exception.getErrorMessages().stream().anyMatch(e -> e.contains("incidentDate")));
        assertTrue(exception.getErrorMessages().stream().anyMatch(e -> e.contains("estimatedCost")));
    }

    @Test
    @DisplayName("Null DTO should trigger IncidentValidationException")
    void validateOrThrow_NullDto_ThrowsException() {
        IncidentValidationException exception = assertThrows(
                IncidentValidationException.class,
                () -> validator.validateOrThrow(null)
        );

        assertEquals("Raw incident extraction DTO is completely null.", exception.getMessage());
    }
}
