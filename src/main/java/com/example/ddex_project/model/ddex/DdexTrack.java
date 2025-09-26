package com.example.ddex_project.model.ddex;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;

import java.util.List;

public class DdexTrack {

    @JacksonXmlProperty(localName = "ISRC")
    private String isrc;

    @JacksonXmlProperty(localName = "ReferenceTitle")
    private DdexRelease.DdexTitle titleObj;

    @JacksonXmlProperty(localName = "Duration")
    private String duration;  // Example: PT3M45S (ISO-8601)

    @JacksonXmlElementWrapper(localName = "Contributors")
    @JacksonXmlProperty(localName = "Artist")
    private List<DdexArtist> contributors;

    public String getTitle() {
        return titleObj != null ? titleObj.getTitleText() : null;
    }

    // Getters & Setters
    public String getIsrc() { return isrc; }
    public void setIsrc(String isrc) { this.isrc = isrc; }

    public DdexRelease.DdexTitle getTitleObj() { return titleObj; }
    public void setTitleObj(DdexRelease.DdexTitle titleObj) { this.titleObj = titleObj; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public List<DdexArtist> getContributors() { return contributors; }
    public void setContributors(List<DdexArtist> contributors) { this.contributors = contributors; }
}

