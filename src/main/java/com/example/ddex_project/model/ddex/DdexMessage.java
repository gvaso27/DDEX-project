package com.example.ddex_project.model.ddex;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.Data;

import java.util.List;

@JacksonXmlRootElement(localName = "NewReleaseMessage", namespace = "http://ddex.net/xml/ern/382")
@JsonIgnoreProperties(ignoreUnknown = true)
public class DdexMessage {

    @JacksonXmlProperty(localName = "Release")
    private DdexRelease release;

    @JacksonXmlElementWrapper(useWrapping = false)
    @JacksonXmlProperty(localName = "SoundRecording")
    private List<DdexTrack> soundRecordings;

    // Getters & Setters
    public DdexRelease getRelease() { return release; }
    public void setRelease(DdexRelease release) { this.release = release; }

    public List<DdexTrack> getSoundRecordings() { return soundRecordings; }
    public void setSoundRecordings(List<DdexTrack> soundRecordings) { this.soundRecordings = soundRecordings; }
}


