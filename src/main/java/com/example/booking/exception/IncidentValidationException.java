package com.example.booking.exception;

import lombok.Getter;

import java.util.Collections;
import java.util.List;

/**
 * Exception thrown when defensive validation fails on extracted incident data.
 * Collects and accumulates all field-level validation errors.
 */
@Getter
public class IncidentValidationException extends RuntimeException {

    private final List<String> errorMessages;

    public IncidentValidationException(String message, List<String> errorMessages) {
        super(message);
        this.errorMessages = errorMessages != null ? Collections.unmodifiableList(errorMessages) : Collections.emptyList();
    }

    public IncidentValidationException(String singleMessage) {
        super(singleMessage);
        this.errorMessages = Collections.singletonList(singleMessage);
    }
}
