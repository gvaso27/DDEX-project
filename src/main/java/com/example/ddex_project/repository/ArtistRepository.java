package com.example.ddex_project.repository;

import com.example.ddex_project.model.Artist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ArtistRepository extends JpaRepository<Artist, Long> {
    Optional<Artist> findByNameAndRole(String artistName, String artistRole);  // Added public modifier
}