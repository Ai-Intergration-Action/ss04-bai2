package com.example.booking.validation;

import com.example.booking.dto.IncidentExtraction;
import com.example.booking.exception.IncidentValidationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Defensive Validator for raw incident extraction data before entity conversion.
 * Accumulates multi-field validation errors to fail gracefully and securely.
 */
@Component
public class DefensiveIncidentValidator {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^(0|\\+84)[3|5|7|8|9][0-9]{8}$");
    private static final Pattern LICENSE_PLATE_PATTERN = Pattern.compile("^[0-9]{2}[A-Z0-9]{1,3}-[0-9]{3,5}(\\.[0-9]{2})?$");

    /**
     * Validates an extraction DTO. Throws IncidentValidationException if any business rule is violated.
     * 
     * @param extraction DTO to validate
     * @throws IncidentValidationException if invalid
     */
    public void validateOrThrow(IncidentExtraction extraction) {
        if (extraction == null) {
            throw new IncidentValidationException("Raw incident extraction DTO is completely null.");
        }

        List<String> errors = new ArrayList<>();

        // 1. Driver Name Validation
        if (extraction.driverName() == null || extraction.driverName().trim().isEmpty()) {
            errors.add("driverName: Driver name is missing or blank.");
        } else if (extraction.driverName().trim().length() < 2 || extraction.driverName().trim().length() > 100) {
            errors.add("driverName: Driver name must be between 2 and 100 characters (actual: '" + extraction.driverName() + "').");
        }

        // 2. Driver Phone Validation
        if (extraction.driverPhone() == null || extraction.driverPhone().trim().isEmpty()) {
            errors.add("driverPhone: Driver contact phone number is required.");
        } else {
            String sanitizedPhone = extraction.driverPhone().replaceAll("[\\s.-]", "");
            if (!PHONE_PATTERN.matcher(sanitizedPhone).matches()) {
                errors.add("driverPhone: Invalid Vietnam phone number format (actual: '" + extraction.driverPhone() + "').");
            }
        }

        // 3. License Plate Validation
        if (extraction.licensePlate() == null || extraction.licensePlate().trim().isEmpty()) {
            errors.add("licensePlate: Vehicle license plate is required.");
        } else {
            String sanitizedPlate = extraction.licensePlate().trim().toUpperCase().replaceAll("\\s", "");
            if (!LICENSE_PLATE_PATTERN.matcher(sanitizedPlate).matches()) {
                errors.add("licensePlate: Invalid vehicle license plate format (actual: '" + extraction.licensePlate() + "').");
            }
        }

        // 4. Incident Date Validation
        if (extraction.incidentDate() != null) {
            if (extraction.incidentDate().isAfter(LocalDate.now().plusDays(1))) {
                errors.add("incidentDate: Incident date cannot be in the future (actual: " + extraction.incidentDate() + ").");
            }
        }

        // 5. Estimated Cost Validation
        if (extraction.estimatedCost() != null) {
            if (extraction.estimatedCost().compareTo(BigDecimal.ZERO) < 0) {
                errors.add("estimatedCost: Estimated damage cost cannot be negative (actual: " + extraction.estimatedCost() + ").");
            }
        }

        // 6. Location Validation
        if (extraction.location() == null || extraction.location().trim().isEmpty()) {
            errors.add("location: Incident location details cannot be empty.");
        }

        if (!errors.isEmpty()) {
            throw new IncidentValidationException(
                    "Defensive validation failed for incident extraction with " + errors.size() + " error(s).",
                    errors
            );
        }
    }
}
