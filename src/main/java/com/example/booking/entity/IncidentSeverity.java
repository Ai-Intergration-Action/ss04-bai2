package com.example.booking.entity;

/**
 * Enumeration for Logistics Incident Severity levels with defensive fallback.
 */
public enum IncidentSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public static IncidentSeverity fromStringSafely(String severityStr) {
        if (severityStr == null || severityStr.isBlank()) {
            return MEDIUM;
        }
        try {
            return IncidentSeverity.valueOf(severityStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return MEDIUM;
        }
    }
}
