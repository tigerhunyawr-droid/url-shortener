package com.taimoor.urlshortener.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.taimoor.urlshortener.dto.CreateShortUrlRequest;
import com.taimoor.urlshortener.model.ShortUrl;
import com.taimoor.urlshortener.repository.ClickEventRepository;
import com.taimoor.urlshortener.repository.ShortUrlRepository;
import com.taimoor.urlshortener.service.ShortUrlService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * End-to-end redirect behaviour against the real Spring context and H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RedirectIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ShortUrlService service;

    @Autowired
    private ShortUrlRepository shortUrls;

    @Autowired
    private ClickEventRepository clickEvents;

    private ShortUrl createLink(String code) {
        CreateShortUrlRequest request = new CreateShortUrlRequest();
        request.setOriginalUrl("https://example.com/landing");
        request.setCustomAlias(code);
        return service.create(request);
    }

    @Test
    void redirectReturns302WithLocationAndRecordsClick() throws Exception {
        ShortUrl url = createLink("go-here");

        mockMvc.perform(get("/go-here")
                        .header("Referer", "https://google.com")
                        .header("User-Agent", "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0)"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/landing"));

        ShortUrl reloaded = shortUrls.findByCode("go-here").orElseThrow();
        assertEquals(1, reloaded.getClickCount());
        assertEquals(1, clickEvents.countByShortUrl(reloaded));
    }

    @Test
    void secondVisitIncrementsAgain() throws Exception {
        createLink("twice1");
        mockMvc.perform(get("/twice1")).andExpect(status().isFound());
        mockMvc.perform(get("/twice1")).andExpect(status().isFound());

        assertEquals(2, shortUrls.findByCode("twice1").orElseThrow().getClickCount());
    }

    @Test
    void unknownCodeReturns404Problem() throws Exception {
        mockMvc.perform(get("/missing1"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", "application/problem+json"));
    }

    @Test
    void expiredLinkReturns410() throws Exception {
        ShortUrl expired = new ShortUrl("old123", "https://example.com",
                Instant.now().minus(1, ChronoUnit.HOURS));
        shortUrls.save(expired);

        mockMvc.perform(get("/old123"))
                .andExpect(status().isGone());
    }

    @Test
    void deactivatedLinkReturns404() throws Exception {
        createLink("off123");
        service.deactivate("off123");

        mockMvc.perform(get("/off123"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownMultiSegmentPathReturns404Not500() throws Exception {
        mockMvc.perform(get("/some/unknown/path"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", "application/problem+json"));
    }

    @Test
    void appRoutesAreNotTreatedAsShortCodes() throws Exception {
        // /h2-console is the H2 console's own route; the redirect controller
        // must not swallow it and answer with a "short link not found" error.
        mockMvc.perform(get("/h2-console"))
                .andExpect(result -> {
                    String body = result.getResponse().getContentAsString();
                    if (body.contains("Short link not found")) {
                        throw new AssertionError(
                                "h2-console was treated as a short code: " + body);
                    }
                });
    }
}
