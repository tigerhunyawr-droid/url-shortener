package com.taimoor.urlshortener.service;

import com.taimoor.urlshortener.dto.ClickStatsResponse;
import com.taimoor.urlshortener.model.ClickEvent;
import com.taimoor.urlshortener.model.ShortUrl;
import com.taimoor.urlshortener.repository.ClickEventRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns raw {@link ClickEvent} rows into the stats the API returns.
 * Per-day bucketing is done in Java (grouping by UTC calendar day) because
 * JPQL has no portable date-truncation; the grouped breakdowns come from
 * JPQL {@code GROUP BY} queries in the repository.
 */
@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    /** Stats always cover the last 30 days (plus today). */
    static final int STATS_WINDOW_DAYS = 30;

    private final ClickEventRepository clickEvents;

    public AnalyticsService(ClickEventRepository clickEvents) {
        this.clickEvents = clickEvents;
    }

    public ClickStatsResponse statsFor(ShortUrl url) {
        long total = clickEvents.countByShortUrl(url);

        Instant since = Instant.now().minus(STATS_WINDOW_DAYS, ChronoUnit.DAYS)
                .truncatedTo(ChronoUnit.DAYS);
        List<ClickEvent> recent = clickEvents
                .findByShortUrlAndClickedAtBetweenOrderByClickedAtAsc(url, since, Instant.now());
        Map<LocalDate, Long> clicksByDay = clicksByDay(recent);

        Map<String, Long> referrers = new LinkedHashMap<>();
        clickEvents.countByReferrer(url).forEach(row ->
                referrers.put((String) row[0], (Long) row[1]));

        Map<String, Long> devices = new LinkedHashMap<>();
        clickEvents.countByDeviceType(url).forEach(row ->
                devices.put(row[0].toString(), (Long) row[1]));

        Map<String, Long> countries = new LinkedHashMap<>();
        clickEvents.countByCountry(url).forEach(row ->
                countries.put((String) row[0], (Long) row[1]));

        return new ClickStatsResponse(url.getCode(), total, clicksByDay,
                referrers, devices, countries);
    }

    /** Groups events by their UTC calendar day; days with no clicks are omitted. */
    static Map<LocalDate, Long> clicksByDay(List<ClickEvent> events) {
        Map<LocalDate, Long> byDay = new TreeMap<>();
        for (ClickEvent event : events) {
            LocalDate day = LocalDate.ofInstant(event.getClickedAt(), ZoneOffset.UTC);
            byDay.merge(day, 1L, Long::sum);
        }
        return byDay;
    }
}
