package com.example.ddex_project.service;

import com.example.ddex_project.model.Artist;
import com.example.ddex_project.model.Release;
import com.example.ddex_project.model.Track;
import com.example.ddex_project.model.ddex.DdexArtist;
import com.example.ddex_project.model.ddex.DdexMessage;
import com.example.ddex_project.model.ddex.DdexTrack;
import com.example.ddex_project.repository.ArtistRepository;
import com.example.ddex_project.repository.ReleaseRepository;
import com.example.ddex_project.repository.TrackRepository;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Optional;

@Service
public class DdexParserService {

    private static final Logger logger = LoggerFactory.getLogger(DdexParserService.class);

    private final ReleaseRepository releaseRepository;
    private final TrackRepository trackRepository;
    private final ArtistRepository artistRepository;
    private final ObjectMapper xmlMapper;

    public DdexParserService(ReleaseRepository releaseRepository,
                             TrackRepository trackRepository,
                             ArtistRepository artistRepository) {
        this.releaseRepository = releaseRepository;
        this.trackRepository = trackRepository;
        this.artistRepository = artistRepository;
        this.xmlMapper = createConfiguredXmlMapper();

        logger.info("DdexParserService initialized");
    }

    /**
     * Creates and configures the XML mapper with proper settings for DDEX parsing
     */
    private XmlMapper createConfiguredXmlMapper() {
        XmlMapper mapper = new XmlMapper();

        // Configure deserialization features
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.configure(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT, true);
        mapper.configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true);
        mapper.configure(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY, true);

        // Register Java Time module for LocalDate parsing
        mapper.registerModule(new JavaTimeModule());

        logger.debug("XML mapper configured for DDEX parsing");
        return mapper;
    }

    /**
     * Main method to parse DDEX XML and save to database
     */
    @Transactional
    public Release parseAndSave(InputStream xmlStream) throws IOException {
        logger.info("Starting DDEX parsing process");

        validateInputStream(xmlStream);

        try {
            // Parse XML to DDEX model
            DdexMessage ddexMessage = xmlMapper.readValue(xmlStream, DdexMessage.class);
            logger.debug("Successfully parsed XML to DDEX model");

            // Validate parsed message
            validateDdexMessage(ddexMessage);

            // Convert and save to database
            Release release = convertAndSave(ddexMessage);

            logger.info("Successfully processed DDEX file. Created release: {} (ID: {})",
                    release.getTitle(), release.getId());

            return release;

        } catch (IOException e) {
            logger.error("Failed to parse XML: {}", e.getMessage());
            throw new IOException("Invalid XML format: " + e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Unexpected error during DDEX processing: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process DDEX file: " + e.getMessage(), e);
        }
    }

    /**
     * Validates the input stream
     */
    private void validateInputStream(InputStream stream) throws IOException {
        if (stream == null) {
            throw new IllegalArgumentException("Input stream cannot be null");
        }

        try {
            if (stream.available() == 0) {
                throw new IllegalArgumentException("Input stream is empty");
            }
        } catch (IOException e) {
            logger.warn("Could not check stream availability: {}", e.getMessage());
            // Continue processing as stream might still be valid
        }
    }

    /**
     * Validates the parsed DDEX message structure
     */
    private void validateDdexMessage(DdexMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("DDEX message is null");
        }

        if (message.getRelease() == null) {
            throw new IllegalArgumentException("DDEX message must contain a Release element");
        }

        var ddexRelease = message.getRelease();

        if (ddexRelease.getTitle() == null || ddexRelease.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Release title is required");
        }

        if (ddexRelease.getIcpn() == null || ddexRelease.getIcpn().trim().isEmpty()) {
            logger.warn("Release ICPN (UPC/EAN) is missing - this may cause issues");
        }

        logger.debug("DDEX message validation completed successfully");
    }

    /**
     * Converts DDEX model to JPA entities and saves to database
     */
    private Release convertAndSave(DdexMessage ddexMessage) {
        var ddexRelease = ddexMessage.getRelease();

        // Check if release already exists
        if (ddexRelease.getIcpn() != null) {
            Optional<Release> existingRelease = releaseRepository.findByReleaseId(ddexRelease.getIcpn());
            if (existingRelease.isPresent()) {
                logger.warn("Release with ICPN {} already exists. Updating existing record.",
                        ddexRelease.getIcpn());
                return updateExistingRelease(existingRelease.get(), ddexMessage);
            }
        }

        // Create new release
        Release release = createNewRelease(ddexMessage);

        // Save release (this will cascade to tracks and artists)
        Release savedRelease = releaseRepository.save(release);

        logger.info("Created new release: {} with {} tracks",
                savedRelease.getTitle(), savedRelease.getTracks().size());

        return savedRelease;
    }

    /**
     * Creates a new Release entity from DDEX data
     */
    private Release createNewRelease(DdexMessage ddexMessage) {
        var ddexRelease = ddexMessage.getRelease();

        Release release = new Release();
        release.setReleaseId(ddexRelease.getIcpn());
        release.setTitle(ddexRelease.getTitle().trim());
        release.setType(ddexRelease.getReleaseType());
        release.setReleaseDate(ddexRelease.getReleaseDate());

        // Process sound recordings (tracks)
        if (ddexMessage.getSoundRecordings() != null && !ddexMessage.getSoundRecordings().isEmpty()) {
            logger.debug("Processing {} sound recordings", ddexMessage.getSoundRecordings().size());

            for (DdexTrack ddexTrack : ddexMessage.getSoundRecordings()) {
                if (ddexTrack != null) {
                    Track track = createTrackFromDdex(ddexTrack, release);
                    release.getTracks().add(track);
                }
            }
        } else {
            logger.warn("No sound recordings found in DDEX message");
        }

        return release;
    }

    /**
     * Creates a Track entity from DDEX track data
     */
    private Track createTrackFromDdex(DdexTrack ddexTrack, Release release) {
        Track track = new Track();

        track.setIsrc(ddexTrack.getIsrc());
        track.setTitle(ddexTrack.getTitle() != null ? ddexTrack.getTitle().trim() : "Unknown Title");
        track.setRelease(release);

        // Parse duration
        if (ddexTrack.getDuration() != null && !ddexTrack.getDuration().trim().isEmpty()) {
            try {
                Duration duration = parseDuration(ddexTrack.getDuration().trim());
                track.setDuration(duration);
                logger.debug("Parsed duration: {} for track: {}", duration, track.getTitle());
            } catch (Exception e) {
                logger.error("Invalid duration format '{}' for track '{}': {}",
                        ddexTrack.getDuration(), track.getTitle(), e.getMessage());
            }
        }

        // Process artists/contributors
        if (ddexTrack.getContributors() != null && !ddexTrack.getContributors().isEmpty()) {
            logger.debug("Processing {} contributors for track: {}",
                    ddexTrack.getContributors().size(), track.getTitle());

            for (DdexArtist ddexArtist : ddexTrack.getContributors()) {
                if (ddexArtist != null && ddexArtist.getName() != null) {
                    Artist artist = createOrFindArtist(ddexArtist);
                    track.getArtists().add(artist);
                }
            }
        }

        return track;
    }

    /**
     * Creates a new Artist or finds an existing one by name and role
     */
    private Artist createOrFindArtist(DdexArtist ddexArtist) {
        String artistName = ddexArtist.getName().trim();
        String artistRole = ddexArtist.getRole() != null ? ddexArtist.getRole().trim() : "Unknown";

        // Try to find existing artist with same name and role
        Optional<Artist> existingArtist = artistRepository.findByNameAndRole(artistName, artistRole);

        if (existingArtist.isPresent()) {
            logger.debug("Found existing artist: {} ({})", artistName, artistRole);
            return existingArtist.get();
        }

        // Create new artist
        Artist artist = new Artist();
        artist.setName(artistName);
        artist.setRole(artistRole);

        logger.debug("Created new artist: {} ({})", artistName, artistRole);
        return artist;
    }

    /**
     * Updates an existing release with new DDEX data
     */
    private Release updateExistingRelease(Release existingRelease, DdexMessage ddexMessage) {
        var ddexRelease = ddexMessage.getRelease();

        // Update release fields
        existingRelease.setTitle(ddexRelease.getTitle().trim());
        existingRelease.setType(ddexRelease.getReleaseType());
        existingRelease.setReleaseDate(ddexRelease.getReleaseDate());

        // Clear existing tracks and add new ones
        existingRelease.getTracks().clear();

        if (ddexMessage.getSoundRecordings() != null) {
            for (DdexTrack ddexTrack : ddexMessage.getSoundRecordings()) {
                if (ddexTrack != null) {
                    Track track = createTrackFromDdex(ddexTrack, existingRelease);
                    existingRelease.getTracks().add(track);
                }
            }
        }

        return releaseRepository.save(existingRelease);
    }

    /**
     * Parses ISO 8601 duration format (PT3M45S) to Java Duration
     */
    private Duration parseDuration(String isoDuration) {
        try {
            return Duration.parse(isoDuration);
        } catch (Exception e) {
            // Try to parse common alternative formats
            if (isoDuration.matches("\\d{2}:\\d{2}:\\d{2}")) {
                // Format: HH:MM:SS
                String[] parts = isoDuration.split(":");
                int hours = Integer.parseInt(parts[0]);
                int minutes = Integer.parseInt(parts[1]);
                int seconds = Integer.parseInt(parts[2]);
                return Duration.ofHours(hours).plusMinutes(minutes).plusSeconds(seconds);
            } else if (isoDuration.matches("\\d{2}:\\d{2}")) {
                // Format: MM:SS
                String[] parts = isoDuration.split(":");
                int minutes = Integer.parseInt(parts[0]);
                int seconds = Integer.parseInt(parts[1]);
                return Duration.ofMinutes(minutes).plusSeconds(seconds);
            } else if (isoDuration.matches("\\d+")) {
                // Format: seconds only
                return Duration.ofSeconds(Long.parseLong(isoDuration));
            }

            throw new IllegalArgumentException("Unsupported duration format: " + isoDuration);
        }
    }

    /**
     * Gets parsing statistics for monitoring/debugging
     */
    public void logParsingStats() {
        long releaseCount = releaseRepository.count();
        long trackCount = trackRepository.count();
        long artistCount = artistRepository.count();

        logger.info("Current database stats - Releases: {}, Tracks: {}, Artists: {}",
                releaseCount, trackCount, artistCount);
    }
}