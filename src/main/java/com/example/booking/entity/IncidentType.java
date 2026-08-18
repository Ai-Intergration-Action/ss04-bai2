package com.example.booking.entity;

/**
 * Enumeration for Logistics Incident Types with safe parsing.
 */
public enum IncidentType {
    TRAFFIC_ACCIDENT,
    ENGINE_BREAKDOWN,
    CARGO_DAMAGE,
    TIRE_PUNCTURE,
    WEATHER_DELAY,
    OTHER;

    public static IncidentType fromStringSafely(String typeStr) {
        if (typeStr == null || typeStr.isBlank()) {
            return OTHER;
        }
        try {
            return IncidentType.valueOf(typeStr.trim().toUpperCase().replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
