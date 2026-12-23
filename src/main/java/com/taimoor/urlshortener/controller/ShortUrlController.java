package com.taimoor.urlshortener.controller;

import com.taimoor.urlshortener.config.ShortenerProperties;
import com.taimoor.urlshortener.dto.CreateShortUrlRequest;
import com.taimoor.urlshortener.dto.ShortUrlResponse;
import com.taimoor.urlshortener.model.ShortUrl;
import com.taimoor.urlshortener.service.AnalyticsService;
import com.taimoor.urlshortener.service.QrCodeService;
import com.taimoor.urlshortener.service.ShortUrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Management API: create links, list them, read stats, fetch QR codes. */
@RestController
@RequestMapping("/api/v1/urls")
@Tag(name = "Short URLs", description = "Create and manage short links and their analytics")
public class ShortUrlController {

    private final ShortUrlService service;
    private final AnalyticsService analytics;
    private final QrCodeService qrCodes;
    private final ShortenerProperties properties;

    public ShortUrlController(ShortUrlService service, AnalyticsService analytics,
                              QrCodeService qrCodes, ShortenerProperties properties) {
        this.service = service;
        this.analytics = analytics;
        this.qrCodes = qrCodes;
        this.properties = properties;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a short link",
            description = "Returns the short URL. Pass customAlias for a readable code, "
                    + "expiresAt for a link that stops working after a date.")
    public ShortUrlResponse create(@Valid @RequestBody CreateShortUrlRequest request) {
        return new ShortUrlResponse(service.create(request), properties.getBaseUrl());
    }

    @GetMapping
    @Operation(summary = "List short links", description = "Newest first, paginated.")
    public Page<ShortUrlResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return service.list(pageable)
                .map(url -> new ShortUrlResponse(url, properties.getBaseUrl()));
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get one short link")
    public ShortUrlResponse get(@PathVariable String code) {
        return new ShortUrlResponse(service.findActive(code), properties.getBaseUrl());
    }

    @GetMapping("/{code}/stats")
    @Operation(summary = "Click analytics for a link",
            description = "Total clicks, clicks per day (last 30 days), top referrers, "
                    + "device breakdown and country breakdown.")
    public com.taimoor.urlshortener.dto.ClickStatsResponse stats(@PathVariable String code) {
        return analytics.statsFor(service.findActive(code));
    }

    @GetMapping(value = "/{code}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "QR code for a link", description = "PNG image of the short URL.")
    public ResponseEntity<byte[]> qr(@PathVariable String code) {
        ShortUrl url = service.findActive(code);
        String shortUrl = properties.getBaseUrl() + "/" + url.getCode();
        byte[] png = qrCodes.generatePng(shortUrl);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header("Content-Disposition",
                        "inline; filename=\"" + url.getCode() + "-qr.png\"")
                .body(png);
    }

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Deactivate a link",
            description = "The code stops redirecting (404) but its analytics are kept.")
    public void delete(@PathVariable String code) {
        service.deactivate(code);
    }
}
