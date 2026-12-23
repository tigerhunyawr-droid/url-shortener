package com.taimoor.urlshortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.taimoor.urlshortener.dto.ClickStatsResponse;
import com.taimoor.urlshortener.model.ClickEvent;
import com.taimoor.urlshortener.model.DeviceType;
import com.taimoor.urlshortener.model.ShortUrl;
import com.taimoor.urlshortener.repository.ClickEventRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnalyticsServiceTest {

    private final ClickEventRepository clickEvents = mock(ClickEventRepository.class);
    private final AnalyticsService analytics = new AnalyticsService(clickEvents);

    private ClickEvent eventOn(ShortUrl url, Instant at) {
        ClickEvent event = new ClickEvent(url, null, null, DeviceType.DESKTOP, "Unknown", null);
        event.setClickedAt(at);
        return event;
    }

    @Test
    void statsAggregatesAllBreakdowns() {
        ShortUrl url = new ShortUrl("abc123", "https://example.com", null);
        when(clickEvents.countByShortUrl(url)).thenReturn(5L);
        when(clickEvents.findByShortUrlAndClickedAtBetweenOrderByClickedAtAsc(
                eq(url), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of());
        List<Object[]> referrers = new java.util.ArrayList<>();
        referrers.add(new Object[]{"https://google.com", 3L});
        referrers.add(new Object[]{"direct", 2L});
        when(clickEvents.countByReferrer(url)).thenReturn(referrers);
        List<Object[]> devices = new java.util.ArrayList<>();
        devices.add(new Object[]{DeviceType.MOBILE, 4L});
        devices.add(new Object[]{DeviceType.DESKTOP, 1L});
        when(clickEvents.countByDeviceType(url)).thenReturn(devices);
        List<Object[]> countries = new java.util.ArrayList<>();
        countries.add(new Object[]{"PK", 5L});
        when(clickEvents.countByCountry(url)).thenReturn(countries);

        ClickStatsResponse stats = analytics.statsFor(url);

        assertEquals("abc123", stats.getCode());
        assertEquals(5L, stats.getTotalClicks());
        assertEquals(3L, stats.getTopReferrers().get("https://google.com"));
        assertEquals(2L, stats.getTopReferrers().get("direct"));
        assertEquals(4L, stats.getDeviceBreakdown().get("MOBILE"));
        assertEquals(1L, stats.getDeviceBreakdown().get("DESKTOP"));
        assertEquals(5L, stats.getCountryBreakdown().get("PK"));
    }

    @Test
    void statsWithNoClicksIsAllEmpty() {
        ShortUrl url = new ShortUrl("abc123", "https://example.com", null);
        when(clickEvents.countByShortUrl(url)).thenReturn(0L);
        when(clickEvents.findByShortUrlAndClickedAtBetweenOrderByClickedAtAsc(
                eq(url), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of());
        when(clickEvents.countByReferrer(url)).thenReturn(List.of());
        when(clickEvents.countByDeviceType(url)).thenReturn(List.of());
        when(clickEvents.countByCountry(url)).thenReturn(List.of());

        ClickStatsResponse stats = analytics.statsFor(url);

        assertEquals(0L, stats.getTotalClicks());
        assertEquals(0, stats.getClicksByDay().size());
        assertEquals(0, stats.getTopReferrers().size());
    }

    @Test
    void clicksByDayGroupsByUtcCalendarDay() {
        ShortUrl url = new ShortUrl("abc123", "https://example.com", null);
        Instant dayOne = LocalDate.of(2026, 12, 20).atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant dayTwo = LocalDate.of(2026, 12, 21).atStartOfDay().toInstant(ZoneOffset.UTC);
        List<ClickEvent> events = List.of(
                eventOn(url, dayOne.plus(2, ChronoUnit.HOURS)),
                eventOn(url, dayOne.plus(20, ChronoUnit.HOURS)),
                eventOn(url, dayTwo.plus(1, ChronoUnit.HOURS)));

        var byDay = AnalyticsService.clicksByDay(events);

        assertEquals(2, byDay.size());
        assertEquals(2L, byDay.get(LocalDate.of(2026, 12, 20)));
        assertEquals(1L, byDay.get(LocalDate.of(2026, 12, 21)));
    }
}
