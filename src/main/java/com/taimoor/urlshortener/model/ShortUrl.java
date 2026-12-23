package com.taimoor.urlshortener.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * One shortened link. The {@code code} is the short part of the URL
 * ({@code /abc123}); {@code clickCount} is a denormalised counter kept in
 * sync with the {@link ClickEvent} rows so the total is a single read.
 * Expired or deactivated links stop redirecting but keep their analytics.
 */
@Entity
@Table(name = "short_urls", indexes = {
        @Index(name = "idx_short_url_code", columnList = "code", unique = true),
        @Index(name = "idx_short_url_created", columnList = "created_at")
})
public class ShortUrl {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Short code — random base62 or a user-chosen alias. Unique. */
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    /** The destination. Only http(s) URLs are accepted. */
    @Column(name = "original_url", nullable = false, length = 2048)
    private String originalUrl;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Null means "never expires". Past this instant the link is gone (410). */
    @Column(name = "expires_at")
    private Instant expiresAt;

    /** Denormalised total clicks; see {@link ClickEvent}. */
    @Column(name = "click_count", nullable = false)
    private long clickCount = 0;

    /** Soft delete: false links 404 and keep their history. */
    @Column(nullable = false)
    private boolean active = true;

    protected ShortUrl() {
        // JPA
    }

    public ShortUrl(String code, String originalUrl, Instant expiresAt) {
        this.code = code;
        this.originalUrl = originalUrl;
        this.createdAt = Instant.now();
        this.expiresAt = expiresAt;
    }

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    public void recordClick() {
        this.clickCount++;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public long getClickCount() {
        return clickCount;
    }

    public void setClickCount(long clickCount) {
        this.clickCount = clickCount;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
