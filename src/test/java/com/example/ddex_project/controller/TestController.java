package com.example.ddex_project.controller;

import com.example.ddex_project.model.Artist;
import com.example.ddex_project.model.Release;
import com.example.ddex_project.model.Track;
import com.example.ddex_project.repository.ArtistRepository;
import com.example.ddex_project.repository.ReleaseRepository;
import com.example.ddex_project.repository.TrackRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
public class TestController {

    private final ReleaseRepository releaseRepository;
    private final TrackRepository trackRepository;
    private final ArtistRepository artistRepository;

    public TestController(ReleaseRepository releaseRepository,
                          TrackRepository trackRepository,
                          ArtistRepository artistRepository) {
        this.releaseRepository = releaseRepository;
        this.trackRepository = trackRepository;
        this.artistRepository = artistRepository;
    }

    @GetMapping("/create-sample-data")
    public Map<String, Object> createSampleData() {
        // Create a test artist
        Artist artist = new Artist();
        artist.setName("Test Artist");
        artist.setRole("MainArtist");
        Artist savedArtist = artistRepository.save(artist);

        // Create a test release
        Release release = new Release();
        release.setReleaseId("TEST123456789");
        release.setTitle("Test Album");
        release.setType("Album");
        release.setReleaseDate(LocalDate.now());
        Release savedRelease = releaseRepository.save(release);

        // Create a test track
        Track track = new Track();
        track.setIsrc("TEST123456789");
        track.setTitle("Test Song");
        track.setRelease(savedRelease);
        track.getArtists().add(savedArtist);
        Track savedTrack = trackRepository.save(track);

        // Return response
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Sample data created successfully");
        response.put("artistId", savedArtist.getId());
        response.put("releaseId", savedRelease.getId());
        response.put("trackId", savedTrack.getId());

        return response;
    }

    @GetMapping("/counts")
    public Map<String, Object> getCounts() {
        Map<String, Object> counts = new HashMap<>();
        counts.put("artists", artistRepository.count());
        counts.put("releases", releaseRepository.count());
        counts.put("tracks", trackRepository.count());
        return counts;
    }
}
