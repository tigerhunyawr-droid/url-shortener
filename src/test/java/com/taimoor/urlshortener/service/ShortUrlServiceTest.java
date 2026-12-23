package com.taimoor.urlshortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taimoor.urlshortener.config.ShortenerProperties;
import com.taimoor.urlshortener.dto.CreateShortUrlRequest;
import com.taimoor.urlshortener.exception.AliasAlreadyExistsException;
import com.taimoor.urlshortener.exception.ExpiredLinkException;
import com.taimoor.urlshortener.exception.ShortUrlNotFoundException;
import com.taimoor.urlshortener.model.ClickEvent;
import com.taimoor.urlshortener.model.DeviceType;
import com.taimoor.urlshortener.model.ShortUrl;
import com.taimoor.urlshortener.repository.ClickEventRepository;
import com.taimoor.urlshortener.repository.ShortUrlRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ShortUrlServiceTest {

    private ShortUrlRepository shortUrls;
    private ClickEventRepository clickEvents;
    private CodeGenerator codeGenerator;
    private DeviceDetector deviceDetector;
    private GeoLocationService geoLocation;
    private ShortUrlService service;

    @BeforeEach
    void setUp() {
        shortUrls = mock(ShortUrlRepository.class);
        clickEvents = mock(ClickEventRepository.class);
        codeGenerator = mock(CodeGenerator.class);
        deviceDetector = mock(DeviceDetector.class);
        geoLocation = mock(GeoLocationService.class);
        service = new ShortUrlService(shortUrls, clickEvents, codeGenerator,
                deviceDetector, geoLocation, new ShortenerProperties());
        when(shortUrls.save(any(ShortUrl.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private CreateShortUrlRequest request(String url, String alias, Instant expiresAt) {
        CreateShortUrlRequest request = new CreateShortUrlRequest();
        request.setOriginalUrl(url);
        request.setCustomAlias(alias);
        request.setExpiresAt(expiresAt);
        return request;
    }

    @Test
    void createsLinkWithRandomCode() {
        when(codeGenerator.generate(6)).thenReturn("aB3x9Q");
        when(shortUrls.existsByCode("aB3x9Q")).thenReturn(false);

        ShortUrl created = service.create(request("https://example.com/long/page", null, null));

        assertEquals("aB3x9Q", created.getCode());
        assertEquals("https://example.com/long/page", created.getOriginalUrl());
        assertEquals(0, created.getClickCount());
        assertTrue(created.isActive());
    }

    @Test
    void retriesCodeGenerationOnCollision() {
        when(codeGenerator.generate(6)).thenReturn("dup111", "free22");
        when(shortUrls.existsByCode("dup111")).thenReturn(true);
        when(shortUrls.existsByCode("free22")).thenReturn(false);

        ShortUrl created = service.create(request("https://example.com", null, null));

        assertEquals("free22", created.getCode());
    }

    @Test
    void createsLinkWithCustomAlias() {
        ShortUrl created = service.create(
                request("https://example.com", "my-project", null));
        assertEquals("my-project", created.getCode());
        verify(shortUrls).save(any(ShortUrl.class));
    }

    @Test
    void customAliasIsLowercased() {
        ShortUrl created = service.create(request("https://example.com", "My-Alias", null));
        assertEquals("my-alias", created.getCode());
    }

    @Test
    void duplicateAliasIsRejected() {
        when(shortUrls.existsByCode("taken")).thenReturn(true);
        assertThrows(AliasAlreadyExistsException.class,
                () -> service.create(request("https://example.com", "taken", null)));
    }

    @Test
    void reservedAliasIsRejected() {
        assertThrows(AliasAlreadyExistsException.class,
                () -> service.create(request("https://example.com", "api", null)));
        assertThrows(AliasAlreadyExistsException.class,
                () -> service.create(request("https://example.com", "h2-console", null)));
    }

    @Test
    void resolvingUnknownCodeThrowsNotFound() {
        when(shortUrls.findByCode("nope12")).thenReturn(Optional.empty());
        assertThrows(ShortUrlNotFoundException.class,
                () -> service.resolveAndRecordClick("nope12", null, null, null));
    }

    @Test
    void resolvingExpiredLinkThrowsGone() {
        ShortUrl expired = new ShortUrl("old123", "https://example.com",
                Instant.now().minus(1, ChronoUnit.HOURS));
        when(shortUrls.findByCode("old123")).thenReturn(Optional.of(expired));
        assertThrows(ExpiredLinkException.class,
                () -> service.resolveAndRecordClick("old123", null, null, null));
    }

    @Test
    void resolvingInactiveLinkThrowsNotFound() {
        ShortUrl inactive = new ShortUrl("off123", "https://example.com", null);
        inactive.setActive(false);
        when(shortUrls.findByCode("off123")).thenReturn(Optional.of(inactive));
        assertThrows(ShortUrlNotFoundException.class,
                () -> service.resolveAndRecordClick("off123", null, null, null));
    }

    @Test
    void resolveRecordsClickAndReturnsDestination() {
        ShortUrl url = new ShortUrl("abc123", "https://example.com/page", null);
        when(shortUrls.findByCode("abc123")).thenReturn(Optional.of(url));
        when(deviceDetector.detect(anyString())).thenReturn(DeviceType.MOBILE);
        when(geoLocation.lookupCountry("203.0.113.7")).thenReturn("PK");

        String target = service.resolveAndRecordClick("abc123",
                "https://google.com", "Mozilla/5.0 (iPhone)", "203.0.113.7");

        assertEquals("https://example.com/page", target);
        assertEquals(1, url.getClickCount());
        ArgumentCaptor<ClickEvent> captor = ArgumentCaptor.forClass(ClickEvent.class);
        verify(clickEvents).save(captor.capture());
        ClickEvent event = captor.getValue();
        assertEquals("https://google.com", event.getReferrer());
        assertEquals(DeviceType.MOBILE, event.getDeviceType());
        assertEquals("PK", event.getCountry());
        assertEquals("203.0.113.7", event.getIpAddress());
    }

    @Test
    void deactivateMarksLinkInactive() {
        ShortUrl url = new ShortUrl("abc123", "https://example.com", null);
        when(shortUrls.findByCode("abc123")).thenReturn(Optional.of(url));
        service.deactivate("abc123");
        assertEquals(false, url.isActive());
    }

    @Test
    void deactivateUnknownCodeThrowsNotFound() {
        when(shortUrls.findByCode("nope12")).thenReturn(Optional.empty());
        assertThrows(ShortUrlNotFoundException.class, () -> service.deactivate("nope12"));
    }
}
