package com.taimoor.urlshortener.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tunable behaviour of the shortener. Everything has a safe default so the
 * app runs with zero configuration; override in application.properties or
 * with environment variables (e.g. {@code SHORTENER_BASE_URL}).
 */
@ConfigurationProperties(prefix = "shortener")
public class ShortenerProperties {

    /**
     * Public base URL used when building the short link shown to the user,
     * e.g. {@code https://sho.rt}. Defaults to the local server address.
     */
    private String baseUrl = "http://localhost:8080";

    /** Length of randomly generated codes (base62 alphabet). */
    private int codeLength = 6;

    /** How many times code generation retries after a collision. */
    private int maxCodeAttempts = 10;

    /** Size in pixels of generated QR codes. */
    private int qrSize = 256;

    /** GeoIP lookup (free ip-api.com, no key) — off by default. */
    private Geoip geoip = new Geoip();

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public int getCodeLength() {
        return codeLength;
    }

    public void setCodeLength(int codeLength) {
        this.codeLength = codeLength;
    }

    public int getMaxCodeAttempts() {
        return maxCodeAttempts;
    }

    public void setMaxCodeAttempts(int maxCodeAttempts) {
        this.maxCodeAttempts = maxCodeAttempts;
    }

    public int getQrSize() {
        return qrSize;
    }

    public void setQrSize(int qrSize) {
        this.qrSize = qrSize;
    }

    public Geoip getGeoip() {
        return geoip;
    }

    public void setGeoip(Geoip geoip) {
        this.geoip = geoip;
    }

    public static class Geoip {
        /** When false (default) every click records country "Unknown". */
        private boolean enabled = false;
        /** Timeout in milliseconds for the lookup HTTP call. */
        private int timeoutMs = 800;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getTimeoutMs() {
            return timeoutMs;
        }

        public void setTimeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
        }
    }
}
