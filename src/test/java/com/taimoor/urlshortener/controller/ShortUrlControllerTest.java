package com.taimoor.urlshortener.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.taimoor.urlshortener.config.ShortenerProperties;
import com.taimoor.urlshortener.dto.ClickStatsResponse;
import com.taimoor.urlshortener.exception.AliasAlreadyExistsException;
import com.taimoor.urlshortener.exception.ShortUrlNotFoundException;
import com.taimoor.urlshortener.model.ShortUrl;
import com.taimoor.urlshortener.service.AnalyticsService;
import com.taimoor.urlshortener.service.QrCodeService;
import com.taimoor.urlshortener.service.ShortUrlService;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ShortUrlController.class)
class ShortUrlControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ShortUrlService service;

    @MockBean
    private AnalyticsService analytics;

    @MockBean
    private QrCodeService qrCodes;

    @MockBean
    private ShortenerProperties properties;

    private ShortUrl link(String code) {
        return new ShortUrl(code, "https://example.com/some/long/page", null);
    }

    @Test
    void createReturns201WithShortUrl() throws Exception {
        when(properties.getBaseUrl()).thenReturn("http://localhost:8080");
        when(service.create(any())).thenReturn(link("abc123"));

        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalUrl": "https://example.com/some/long/page"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("abc123"))
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/abc123"))
                .andExpect(jsonPath("$.originalUrl").value("https://example.com/some/long/page"))
                .andExpect(jsonPath("$.clickCount").value(0));
    }

    @Test
    void createWithInvalidUrlReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalUrl": "not-a-url"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.originalUrl").exists());
    }

    @Test
    void createWithPastExpiryReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalUrl": "https://example.com", "expiresAt": "2020-01-01T00:00:00Z"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithTakenAliasReturns409() throws Exception {
        when(service.create(any())).thenThrow(new AliasAlreadyExistsException("taken"));

        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalUrl": "https://example.com", "customAlias": "taken"}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Alias already taken"));
    }

    @Test
    void getUnknownCodeReturns404() throws Exception {
        when(service.findActive("nope12")).thenThrow(new ShortUrlNotFoundException("nope12"));

        mockMvc.perform(get("/api/v1/urls/nope12"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Short link not found"));
    }

    @Test
    void listReturnsPage() throws Exception {
        when(properties.getBaseUrl()).thenReturn("http://localhost:8080");
        when(service.list(any())).thenReturn(new PageImpl<>(java.util.List.of(link("abc123"))));

        mockMvc.perform(get("/api/v1/urls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value("abc123"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void statsReturnsAnalytics() throws Exception {
        when(service.findActive("abc123")).thenReturn(link("abc123"));
        when(analytics.statsFor(any())).thenReturn(new ClickStatsResponse("abc123", 7L,
                Map.of(), Map.of("direct", 7L), Map.of("MOBILE", 7L), Map.of("Unknown", 7L)));

        mockMvc.perform(get("/api/v1/urls/abc123/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClicks").value(7))
                .andExpect(jsonPath("$.topReferrers.direct").value(7));
    }

    @Test
    void qrReturnsPng() throws Exception {
        byte[] fakePng = {(byte) 0x89, 0x50, 0x4E, 0x47, 1, 2, 3};
        when(service.findActive("abc123")).thenReturn(link("abc123"));
        when(properties.getBaseUrl()).thenReturn("http://localhost:8080");
        when(qrCodes.generatePng(eq("http://localhost:8080/abc123"))).thenReturn(fakePng);

        mockMvc.perform(get("/api/v1/urls/abc123/qr"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(content().bytes(fakePng));
    }

    @Test
    void deleteReturns204() throws Exception {
        doNothing().when(service).deactivate("abc123");
        mockMvc.perform(delete("/api/v1/urls/abc123"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteUnknownCodeReturns404() throws Exception {
        doThrow(new ShortUrlNotFoundException("nope12")).when(service).deactivate("nope12");
        mockMvc.perform(delete("/api/v1/urls/nope12"))
                .andExpect(status().isNotFound());
    }
}
