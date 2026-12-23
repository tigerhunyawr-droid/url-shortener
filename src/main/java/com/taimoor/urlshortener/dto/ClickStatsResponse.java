package com.taimoor.urlshortener.dto;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Analytics for one short link, as returned by {@code GET /api/v1/urls/{code}/stats}. */
public class ClickStatsResponse {

    private final String code;
    private final long totalClicks;
    /** Clicks per calendar day (UTC), oldest first, last 30 days. */
    private final Map<LocalDate, Long> clicksByDay;
    /** Referrer (or "direct") -> clicks, most clicks first. */
    private final Map<String, Long> topReferrers;
    /** Device type name -> clicks, most clicks first. */
    private final Map<String, Long> deviceBreakdown;
    /** Country code (or "Unknown") -> clicks, most clicks first. */
    private final Map<String, Long> countryBreakdown;

    public ClickStatsResponse(String code, long totalClicks,
                              Map<LocalDate, Long> clicksByDay,
                              Map<String, Long> topReferrers,
                              Map<String, Long> deviceBreakdown,
                              Map<String, Long> countryBreakdown) {
        this.code = code;
        this.totalClicks = totalClicks;
        this.clicksByDay = new LinkedHashMap<>(clicksByDay);
        this.topReferrers = new LinkedHashMap<>(topReferrers);
        this.deviceBreakdown = new LinkedHashMap<>(deviceBreakdown);
        this.countryBreakdown = new LinkedHashMap<>(countryBreakdown);
    }

    public String getCode() {
        return code;
    }

    public long getTotalClicks() {
        return totalClicks;
    }

    public Map<LocalDate, Long> getClicksByDay() {
        return clicksByDay;
    }

    public Map<String, Long> getTopReferrers() {
        return topReferrers;
    }

    public Map<String, Long> getDeviceBreakdown() {
        return deviceBreakdown;
    }

    public Map<String, Long> getCountryBreakdown() {
        return countryBreakdown;
    }
}
