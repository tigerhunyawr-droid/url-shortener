package com.taimoor.urlshortener.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Body of {@code POST /api/v1/urls}. */
public class CreateShortUrlRequest {

    @NotBlank(message = "originalUrl must not be blank")
    @Size(max = 2048, message = "originalUrl must be at most 2048 characters")
    @Pattern(regexp = "^https?://[^\\s/$.?#].[^\\s]*$",
            message = "originalUrl must be a valid http(s) URL")
    private String originalUrl;

    /**
     * Optional human-readable code, e.g. {@code my-project}. 3–30 chars of
     * letters, digits, dash or underscore. When absent a random code is used.
     */
    @Pattern(regexp = "^[A-Za-z0-9_-]{3,30}$",
            message = "customAlias must be 3-30 characters of letters, digits, '-' or '_'")
    private String customAlias;

    /** Optional expiry. Must be in the future; null means "never expires". */
    @Future(message = "expiresAt must be in the future")
    private Instant expiresAt;

    public String getOriginalUrl() {
        return originalUrl;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    public String getCustomAlias() {
        return customAlias;
    }

    public void setCustomAlias(String customAlias) {
        this.customAlias = customAlias;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }
}
