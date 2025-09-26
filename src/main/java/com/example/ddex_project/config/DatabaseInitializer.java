package com.example.ddex_project.config;

import com.example.ddex_project.repository.ArtistRepository;
import com.example.ddex_project.repository.ReleaseRepository;
import com.example.ddex_project.repository.TrackRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseInitializer.class);

    private final ReleaseRepository releaseRepository;
    private final TrackRepository trackRepository;
    private final ArtistRepository artistRepository;

    public DatabaseInitializer(ReleaseRepository releaseRepository,
                               TrackRepository trackRepository,
                               ArtistRepository artistRepository) {
        this.releaseRepository = releaseRepository;
        this.trackRepository = trackRepository;
        this.artistRepository = artistRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        logger.info("🚀 Initializing database tables...");

        // These calls will trigger Hibernate to create the tables
        long artistCount = artistRepository.count();
        long releaseCount = releaseRepository.count();
        long trackCount = trackRepository.count();

        logger.info("✅ Database tables created successfully!");
        logger.info("📊 Current counts - Artists: {}, Releases: {}, Tracks: {}",
                artistCount, releaseCount, trackCount);
        logger.info("🌐 You can now view tables at: http://localhost:8080/h2-console");
    }
}