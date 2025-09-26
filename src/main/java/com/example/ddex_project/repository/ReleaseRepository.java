package com.example.ddex_project.repository;

import com.example.ddex_project.model.Release;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReleaseRepository extends JpaRepository<Release, Long> {

    Optional<Release> findByReleaseId(String icpn);
}
