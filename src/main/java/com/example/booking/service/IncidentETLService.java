package com.example.booking.service;

import com.example.booking.dto.IncidentExtraction;
import com.example.booking.entity.IncidentReport;
import com.example.booking.repository.IncidentReportRepository;
import com.example.booking.validation.DefensiveIncidentValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

/**
 * Service implementing Defensive ETL pipeline for driver incident reports.
 * AI BeanOutputConverter -> IncidentExtraction (DTO) -> Defensive Validation -> IncidentReport (JPA Entity) -> Database.
 */
@Service
public class IncidentETLService {

    private static final Logger log = LoggerFactory.getLogger(IncidentETLService.class);

    private final ChatClient chatClient;
    private final DefensiveIncidentValidator validator;
    private final IncidentReportRepository repository;
    private final BeanOutputConverter<IncidentExtraction> outputConverter;

    public IncidentETLService(ChatClient.Builder chatClientBuilder,
                              DefensiveIncidentValidator validator,
                              IncidentReportRepository repository) {
        this.chatClient = chatClientBuilder.build();
        this.validator = validator;
        this.repository = repository;
        this.outputConverter = new BeanOutputConverter<>(IncidentExtraction.class);
    }

    /**
     * Extracts unstructured driver incident text into validated and saved JPA Entity.
     * 
     * @param rawText Unstructured driver message
     * @return Persisted IncidentReport
     */
    @Transactional
    public IncidentReport extractAndSaveIncident(String rawText) {
        log.info("Starting Defensive ETL for incident message: [{}]", rawText);

        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException("Driver raw text message cannot be null or empty.");
        }

        // 1. Extract raw DTO from LLM using BeanOutputConverter
        IncidentExtraction extraction = extractFromText(rawText);
        log.info("Extracted raw DTO from AI: {}", extraction);

        // 2. Perform Defensive Validation
        validator.validateOrThrow(extraction);
        log.info("Defensive validation passed for driver: {}", extraction.driverName());

        // 3. Map DTO to JPA Entity
        String incidentCode = generateIncidentCode();
        IncidentReport entity = IncidentReport.fromExtraction(extraction, incidentCode);

        // 4. Save to Database
        IncidentReport saved = repository.save(entity);
        log.info("Successfully persisted IncidentReport with ID [{}] and Code [{}]", saved.getId(), saved.getIncidentCode());

        return saved;
    }

    /**
     * Calls LLM to parse text into IncidentExtraction DTO.
     */
    public IncidentExtraction extractFromText(String rawText) {
        String promptString = """
                You are an expert AI logistics dispatcher assistant.
                Your task is to analyze the driver's raw message and extract incident information according to the JSON format.
                
                Driver message:
                {rawText}
                
                {format}
                """;

        PromptTemplate promptTemplate = new PromptTemplate(promptString);
        String format = outputConverter.getFormat();

        String responseContent = chatClient.prompt()
                .user(promptTemplate.create(Map.of("rawText", rawText, "format", format)).getContents())
                .call()
                .content();

        return outputConverter.convert(responseContent);
    }

    private String generateIncidentCode() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "INC-" + dateStr + "-" + randomSuffix;
    }
}
