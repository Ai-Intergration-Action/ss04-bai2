package com.example.booking.controller;

import com.example.booking.dto.ExtractionRequest;
import com.example.booking.entity.IncidentReport;
import com.example.booking.repository.IncidentReportRepository;
import com.example.booking.service.IncidentETLService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller exposing endpoints for driver incident extraction, ETL execution, and database retrieval.
 */
@RestController
@RequestMapping("/api/v1/incident")
public class IncidentETLController {

    private static final Logger log = LoggerFactory.getLogger(IncidentETLController.class);

    private final IncidentETLService incidentETLService;
    private final IncidentReportRepository incidentReportRepository;

    public IncidentETLController(IncidentETLService incidentETLService,
                                  IncidentReportRepository incidentReportRepository) {
        this.incidentETLService = incidentETLService;
        this.incidentReportRepository = incidentReportRepository;
    }

    /**
     * Extracts structured incident data from unstructured driver message, validates defensively, and saves to DB.
     * 
     * @param request ExtractionRequest containing raw text
     * @return Saved IncidentReport entity
     */
    @PostMapping("/extract")
    public ResponseEntity<IncidentReport> extractIncident(@Valid @RequestBody ExtractionRequest request) {
        log.info("Received incident extraction request.");
        IncidentReport savedReport = incidentETLService.extractAndSaveIncident(request.rawText());
        return ResponseEntity.status(HttpStatus.CREATED).body(savedReport);
    }

    /**
     * Retrieves all saved incident reports.
     */
    @GetMapping("/reports")
    public ResponseEntity<List<IncidentReport>> getAllIncidentReports() {
        return ResponseEntity.ok(incidentReportRepository.findAll());
    }

    /**
     * Retrieves an incident report by ID.
     */
    @GetMapping("/reports/{id}")
    public ResponseEntity<IncidentReport> getIncidentReportById(@PathVariable Long id) {
        return incidentReportRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
