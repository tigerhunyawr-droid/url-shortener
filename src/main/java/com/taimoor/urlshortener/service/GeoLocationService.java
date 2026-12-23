package com.taimoor.urlshortener.service;

import com.taimoor.urlshortener.config.ShortenerProperties;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Country lookup for a visitor IP.
 *
 * <p>Country data is the one analytics feature that needs an outside source.
 * This service is honest about that: it is <b>disabled by default</b> and
 * every click then records {@code "Unknown"}. Enable it with
 * {@code shortener.geoip.enabled=true} and it uses the free ip-api.com
 * endpoint (no API key, 45 requests/minute on the free tier) with a short
 * timeout and a per-IP cache, so a slow or failing lookup never slows down
 * a redirect — any failure degrades to {@code "Unknown"}.</p>
 *
 * <p>Private and loopback addresses are reported as {@code "Local"} without
 * any HTTP call. Swap this class for a MaxMind GeoLite2 database lookup if
 * you need offline, high-volume resolution.</p>
 */
@Service
public class GeoLocationService {

    private static final Logger log = LoggerFactory.getLogger(GeoLocationService.class);

    private final ShortenerProperties properties;
    private final ConcurrentMap<String, String> cache = new ConcurrentHashMap<>();

    public GeoLocationService(ShortenerProperties properties) {
        this.properties = properties;
    }

    public String lookupCountry(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return "Unknown";
        }
        if (isPrivateOrLoopback(ipAddress)) {
            return "Local";
        }
        if (!properties.getGeoip().isEnabled()) {
            return "Unknown";
        }
        return cache.computeIfAbsent(ipAddress, this::lookupRemote);
    }

    private String lookupRemote(String ipAddress) {
        try {
            String encoded = URLEncoder.encode(ipAddress, StandardCharsets.UTF_8);
            URL url = new URL("http://ip-api.com/json/" + encoded + "?fields=status,countryCode");
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(properties.getGeoip().getTimeoutMs());
            connection.setReadTimeout(properties.getGeoip().getTimeoutMs());
            connection.setRequestProperty("Accept", "application/json");
            try (InputStream in = connection.getInputStream()) {
                String body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                // Tiny hand-rolled parse: the response is {"status":"success","countryCode":"PK"}.
                if (body.contains("\"status\":\"success\"")) {
                    int start = body.indexOf("\"countryCode\":\"");
                    if (start >= 0) {
                        int valueStart = start + "\"countryCode\":\"".length();
                        int valueEnd = body.indexOf('"', valueStart);
                        if (valueEnd > valueStart) {
                            return body.substring(valueStart, valueEnd);
                        }
                    }
                }
            } finally {
                connection.disconnect();
            }
        } catch (IOException | RuntimeException e) {
            log.debug("GeoIP lookup failed for {}: {}", ipAddress, e.toString());
        }
        return "Unknown";
    }

    static boolean isPrivateOrLoopback(String ip) {
        String address = ip.trim();
        return address.equals("127.0.0.1")
                || address.equals("::1")
                || address.equals("0:0:0:0:0:0:0:1")
                || address.startsWith("10.")
                || address.startsWith("192.168.")
                || address.startsWith("172.16.") || address.startsWith("172.17.")
                || address.startsWith("172.18.") || address.startsWith("172.19.")
                || address.startsWith("172.2") && isSecondOctetInRange(address, 20, 29)
                || address.startsWith("172.30.") || address.startsWith("172.31.")
                || address.startsWith("169.254.")
                || address.startsWith("fe80:")
                || address.startsWith("fc00:")
                || address.startsWith("fd");
    }

    private static boolean isSecondOctetInRange(String ip, int from, int to) {
        try {
            int second = Integer.parseInt(ip.split("\\.")[1]);
            return second >= from && second <= to;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
