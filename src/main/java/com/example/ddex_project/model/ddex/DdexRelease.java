package com.example.ddex_project.model.ddex;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;

import java.time.LocalDate;

public class DdexRelease {

    @JacksonXmlProperty(localName = "ICPN")   // UPC/EAN
    private String icpn;

    @JacksonXmlProperty(localName = "ReferenceTitle")
    private DdexTitle titleObj;

    @JacksonXmlProperty(localName = "ReleaseType")
    private String releaseType;               // Album / Single / Compilation

    @JacksonXmlProperty(localName = "ReleaseDate")
    private LocalDate releaseDate;

    // Flattened convenience getter
    public String getTitle() {
        return titleObj != null ? titleObj.getTitleText() : null;
    }

    // Getters & Setters
    public String getIcpn() { return icpn; }
    public void setIcpn(String icpn) { this.icpn = icpn; }

    public DdexTitle getTitleObj() { return titleObj; }
    public void setTitleObj(DdexTitle titleObj) { this.titleObj = titleObj; }

    public String getReleaseType() { return releaseType; }
    public void setReleaseType(String releaseType) { this.releaseType = releaseType; }

    public LocalDate getReleaseDate() { return releaseDate; }
    public void setReleaseDate(LocalDate releaseDate) { this.releaseDate = releaseDate; }

    /** Nested class for ReferenceTitle node */
    public static class DdexTitle {
        @JacksonXmlProperty(localName = "TitleText")
        private String titleText;
        public String getTitleText() { return titleText; }
        public void setTitleText(String titleText) { this.titleText = titleText; }
    }
}
