package com.taimoor.urlshortener.dto;

import com.taimoor.urlshortener.model.ShortUrl;
import java.time.Instant;

/** What the API returns for a short link. */
public class ShortUrlResponse {

    private final String code;
    private final String shortUrl;
    private final String originalUrl;
    private final Instant createdAt;
    private final Instant expiresAt;
    private final long clickCount;
    private final boolean active;

    public ShortUrlResponse(ShortUrl url, String baseUrl) {
        this.code = url.getCode();
        this.shortUrl = baseUrl + "/" + url.getCode();
        this.originalUrl = url.getOriginalUrl();
        this.createdAt = url.getCreatedAt();
        this.expiresAt = url.getExpiresAt();
        this.clickCount = url.getClickCount();
        this.active = url.isActive();
    }

    public String getCode() {
        return code;
    }

    public String getShortUrl() {
        return shortUrl;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public long getClickCount() {
        return clickCount;
    }

    public boolean isActive() {
        return active;
    }
}
