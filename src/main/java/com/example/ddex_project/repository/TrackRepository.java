package com.example.ddex_project.repository;

import com.example.ddex_project.model.Track;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackRepository  extends JpaRepository<Track, Long> {

}
