package com.taimoor.urlshortener.repository;

import com.taimoor.urlshortener.model.ClickEvent;
import com.taimoor.urlshortener.model.ShortUrl;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Analytics reads. Group-by queries are plain JPQL (portable across H2 and
 * PostgreSQL); per-day bucketing happens in {@code AnalyticsService} because
 * JPQL has no portable date-truncation.
 */
public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    List<ClickEvent> findByShortUrlAndClickedAtBetweenOrderByClickedAtAsc(
            ShortUrl shortUrl, Instant from, Instant to);

    long countByShortUrl(ShortUrl shortUrl);

    @Query("SELECT COALESCE(c.referrer, 'direct'), COUNT(c) FROM ClickEvent c "
            + "WHERE c.shortUrl = :url GROUP BY c.referrer ORDER BY COUNT(c) DESC")
    List<Object[]> countByReferrer(@Param("url") ShortUrl url);

    @Query("SELECT c.deviceType, COUNT(c) FROM ClickEvent c "
            + "WHERE c.shortUrl = :url GROUP BY c.deviceType ORDER BY COUNT(c) DESC")
    List<Object[]> countByDeviceType(@Param("url") ShortUrl url);

    @Query("SELECT COALESCE(c.country, 'Unknown'), COUNT(c) FROM ClickEvent c "
            + "WHERE c.shortUrl = :url GROUP BY c.country ORDER BY COUNT(c) DESC")
    List<Object[]> countByCountry(@Param("url") ShortUrl url);
}
