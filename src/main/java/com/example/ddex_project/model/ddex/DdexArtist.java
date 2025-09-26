package com.example.ddex_project.model.ddex;

import com.fasterxml.jackson.dataformat.xml.annotation.*;

/**
 * Represents an <Artist> contributor inside <SoundRecording>.
 */
public class DdexArtist {

    @JacksonXmlProperty(localName = "ArtistName")
    private String name;

    @JacksonXmlProperty(localName = "ArtistRole")
    private String role;  // MainArtist, FeaturedArtist, etc.

    // Getters & Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}

