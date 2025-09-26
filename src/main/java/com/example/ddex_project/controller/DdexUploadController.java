package com.example.ddex_project.controller;

import com.example.ddex_project.model.Release;
import com.example.ddex_project.repository.ReleaseRepository;
import com.example.ddex_project.service.DdexParserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/ddex")
@CrossOrigin(origins = "*") // Configure properly for production
public class DdexUploadController {

    private static final Logger logger = LoggerFactory.getLogger(DdexUploadController.class);

    private final DdexParserService parserService;
    private final ReleaseRepository releaseRepository;

    public DdexUploadController(DdexParserService parserService, ReleaseRepository releaseRepository) {
        this.parserService = parserService;
        this.releaseRepository = releaseRepository;
    }

    /**
     * Upload and process DDEX XML file
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        logger.info("Received file upload request: {}", file.getOriginalFilename());

        // Validate file
        ResponseEntity<Map<String, Object>> validationError = validateFile(file);
        if (validationError != null) {
            return validationError;
        }

        try {
            // Process the file
            Release savedRelease = parserService.parseAndSave(file.getInputStream());

            // Create success response
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "DDEX file processed successfully");
            response.put("release", createReleaseResponse(savedRelease));

            logger.info("Successfully processed file: {} -> Release ID: {}",
                    file.getOriginalFilename(), savedRelease.getId());

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            logger.error("IO error processing file {}: {}", file.getOriginalFilename(), e.getMessage());
            return createErrorResponse(HttpStatus.BAD_REQUEST,
                    "Invalid file format",
                    e.getMessage());

        } catch (IllegalArgumentException e) {
            logger.error("Validation error processing file {}: {}", file.getOriginalFilename(), e.getMessage());
            return createErrorResponse(HttpStatus.BAD_REQUEST,
                    "Invalid DDEX data",
                    e.getMessage());

        } catch (Exception e) {
            logger.error("Unexpected error processing file {}: {}", file.getOriginalFilename(), e.getMessage(), e);
            return createErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Internal server error",
                    "Please try again later");
        }
    }

    /**
     * Get all releases
     */
    @GetMapping("/releases")
    public ResponseEntity<Map<String, Object>> getAllReleases() {
        try {
            List<Release> releases = releaseRepository.findAll();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("count", releases.size());
            response.put("releases", releases);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching releases: {}", e.getMessage(), e);
            return createErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to fetch releases",
                    e.getMessage());
        }
    }

    /**
     * Get specific release by ID
     */
    @GetMapping("/releases/{id}")
    public ResponseEntity<Map<String, Object>> getRelease(@PathVariable Long id) {
        try {
            Optional<Release> release = releaseRepository.findById(id);

            if (release.isPresent()) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("release", release.get());

                return ResponseEntity.ok(response);
            } else {
                return createErrorResponse(HttpStatus.NOT_FOUND,
                        "Release not found",
                        "No release found with ID: " + id);
            }

        } catch (Exception e) {
            logger.error("Error fetching release {}: {}", id, e.getMessage(), e);
            return createErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to fetch release",
                    e.getMessage());
        }
    }

    /**
     * Get parsing statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        try {
            parserService.logParsingStats();

            Map<String, Object> stats = new HashMap<>();
            stats.put("totalReleases", releaseRepository.count());
            stats.put("success", true);

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            logger.error("Error fetching stats: {}", e.getMessage(), e);
            return createErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to fetch statistics",
                    e.getMessage());
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "DDEX Parser");
        response.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(response);
    }

    /**
     * Validates uploaded file
     */
    private ResponseEntity<Map<String, Object>> validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return createErrorResponse(HttpStatus.BAD_REQUEST,
                    "Invalid file",
                    "File is empty or not provided");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".xml")) {
            return createErrorResponse(HttpStatus.BAD_REQUEST,
                    "Invalid file type",
                    "Only XML files are allowed");
        }

        // Check file size (e.g., max 10MB)
        long maxSize = 10 * 1024 * 1024; // 10MB
        if (file.getSize() > maxSize) {
            return createErrorResponse(HttpStatus.BAD_REQUEST,
                    "File too large",
                    "File size must not exceed 10MB");
        }

        return null; // No validation errors
    }

    /**
     * Creates error response
     */
    private ResponseEntity<Map<String, Object>> createErrorResponse(HttpStatus status, String error, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("error", error);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.status(status).body(response);
    }

    /**
     * Creates release response object
     */
    private Map<String, Object> createReleaseResponse(Release release) {
        Map<String, Object> releaseInfo = new HashMap<>();
        releaseInfo.put("id", release.getId());
        releaseInfo.put("releaseId", release.getReleaseId());
        releaseInfo.put("title", release.getTitle());
        releaseInfo.put("type", release.getType());
        releaseInfo.put("releaseDate", release.getReleaseDate());
        releaseInfo.put("trackCount", release.getTracks() != null ? release.getTracks().size() : 0);

        return releaseInfo;
    }
}
