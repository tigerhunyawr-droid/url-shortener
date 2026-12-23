package com.taimoor.urlshortener.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * One recorded visit to a short link. The raw data behind the analytics:
 * when it happened, where the visitor came from (referrer), what device
 * they used, and — when GeoIP is enabled — their country.
 */
@Entity
@Table(name = "click_events", indexes = {
        @Index(name = "idx_click_short_url", columnList = "short_url_id"),
        @Index(name = "idx_click_clicked_at", columnList = "clicked_at")
})
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "short_url_id", nullable = false)
    private ShortUrl shortUrl;

    @Column(name = "clicked_at", nullable = false)
    private Instant clickedAt;

    /** Full referrer URL, or null for direct visits. */
    @Column(length = 2048)
    private String referrer;

    /** Raw User-Agent string, kept for debugging and re-analysis. */
    @Column(name = "user_agent", length = 1024)
    private String userAgent;

    @Enumerated(EnumType.STRING)
    @Column(name = "device_type", nullable = false, length = 20)
    private DeviceType deviceType;

    /** ISO country code (e.g. "PK") or "Unknown" when GeoIP is off. */
    @Column(length = 10)
    private String country;

    /** Visitor IP, stored only so repeat lookups can be cached. */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    protected ClickEvent() {
        // JPA
    }

    public ClickEvent(ShortUrl shortUrl, String referrer, String userAgent,
                      DeviceType deviceType, String country, String ipAddress) {
        this.shortUrl = shortUrl;
        this.clickedAt = Instant.now();
        this.referrer = referrer;
        this.userAgent = userAgent;
        this.deviceType = deviceType;
        this.country = country;
        this.ipAddress = ipAddress;
    }

    public Long getId() {
        return id;
    }

    public ShortUrl getShortUrl() {
        return shortUrl;
    }

    public Instant getClickedAt() {
        return clickedAt;
    }

    public void setClickedAt(Instant clickedAt) {
        this.clickedAt = clickedAt;
    }

    public String getReferrer() {
        return referrer;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public DeviceType getDeviceType() {
        return deviceType;
    }

    public String getCountry() {
        return country;
    }

    public String getIpAddress() {
        return ipAddress;
    }
}
