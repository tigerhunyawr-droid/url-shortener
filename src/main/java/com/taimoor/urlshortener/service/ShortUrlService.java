package com.taimoor.urlshortener.service;

import com.taimoor.urlshortener.config.ShortenerProperties;
import com.taimoor.urlshortener.dto.CreateShortUrlRequest;
import com.taimoor.urlshortener.exception.AliasAlreadyExistsException;
import com.taimoor.urlshortener.exception.ExpiredLinkException;
import com.taimoor.urlshortener.exception.ShortUrlNotFoundException;
import com.taimoor.urlshortener.model.ClickEvent;
import com.taimoor.urlshortener.model.ShortUrl;
import com.taimoor.urlshortener.repository.ClickEventRepository;
import com.taimoor.urlshortener.repository.ShortUrlRepository;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Core shortener logic: create links, resolve codes on redirect, and record
 * a click event for every visit.
 */
@Service
@Transactional
public class ShortUrlService {

    /**
     * Codes that must never be handed out — they collide with the app's own
     * routes (API, docs, console, health checks). The redirect controller
     * also refuses to treat them as codes.
     */
    static final Set<String> RESERVED_CODES = Set.of(
            "api", "actuator", "swagger-ui", "swagger-ui.html", "v3",
            "h2-console", "error", "health", "info", "login", "admin",
            "urls", "static", "assets", "favicon.ico");

    private final ShortUrlRepository shortUrls;
    private final ClickEventRepository clickEvents;
    private final CodeGenerator codeGenerator;
    private final DeviceDetector deviceDetector;
    private final GeoLocationService geoLocation;
    private final ShortenerProperties properties;

    public ShortUrlService(ShortUrlRepository shortUrls,
                           ClickEventRepository clickEvents,
                           CodeGenerator codeGenerator,
                           DeviceDetector deviceDetector,
                           GeoLocationService geoLocation,
                           ShortenerProperties properties) {
        this.shortUrls = shortUrls;
        this.clickEvents = clickEvents;
        this.codeGenerator = codeGenerator;
        this.deviceDetector = deviceDetector;
        this.geoLocation = geoLocation;
        this.properties = properties;
    }

    /** Creates a link: random code, or the requested alias when free. */
    public ShortUrl create(CreateShortUrlRequest request) {
        String code = request.getCustomAlias() == null || request.getCustomAlias().isBlank()
                ? generateUniqueCode()
                : claimAlias(request.getCustomAlias());
        ShortUrl url = new ShortUrl(code, request.getOriginalUrl(), request.getExpiresAt());
        return shortUrls.save(url);
    }

    @Transactional(readOnly = true)
    public ShortUrl findActive(String code) {
        ShortUrl url = shortUrls.findByCode(code)
                .filter(ShortUrl::isActive)
                .orElseThrow(() -> new ShortUrlNotFoundException(code));
        if (url.isExpired()) {
            throw new ExpiredLinkException(code);
        }
        return url;
    }

    /**
     * Resolves a code to its destination and records the click. The counter
     * and the event are saved in the same transaction as the read, so the
     * total never drifts from the event log.
     */
    public String resolveAndRecordClick(String code, String referrer,
                                        String userAgent, String ipAddress) {
        ShortUrl url = findActive(code);
        url.recordClick();
        shortUrls.save(url);
        ClickEvent event = new ClickEvent(url, blankToNull(referrer), blankToNull(userAgent),
                deviceDetector.detect(userAgent),
                geoLocation.lookupCountry(ipAddress),
                blankToNull(ipAddress));
        clickEvents.save(event);
        return url.getOriginalUrl();
    }

    @Transactional(readOnly = true)
    public Page<ShortUrl> list(Pageable pageable) {
        return shortUrls.findAll(pageable);
    }

    /** Soft delete: the code stops redirecting but its analytics stay. */
    public void deactivate(String code) {
        ShortUrl url = shortUrls.findByCode(code)
                .orElseThrow(() -> new ShortUrlNotFoundException(code));
        url.setActive(false);
        shortUrls.save(url);
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < properties.getMaxCodeAttempts(); attempt++) {
            String candidate = codeGenerator.generate(properties.getCodeLength());
            if (!isReserved(candidate) && !shortUrls.existsByCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique short code after "
                + properties.getMaxCodeAttempts() + " attempts.");
    }

    private String claimAlias(String alias) {
        String normalized = alias.toLowerCase(Locale.ROOT);
        if (isReserved(normalized)) {
            throw new AliasAlreadyExistsException(alias);
        }
        if (shortUrls.existsByCode(normalized)) {
            throw new AliasAlreadyExistsException(alias);
        }
        return normalized;
    }

    static boolean isReserved(String code) {
        return RESERVED_CODES.contains(code.toLowerCase(Locale.ROOT));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
