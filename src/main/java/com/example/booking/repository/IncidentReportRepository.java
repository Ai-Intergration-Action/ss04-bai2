package com.example.booking.repository;

import com.example.booking.entity.IncidentReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IncidentReportRepository extends JpaRepository<IncidentReport, Long> {
    Optional<IncidentReport> findByIncidentCode(String incidentCode);
    Optional<IncidentReport> findByLicensePlate(String licensePlate);
}
