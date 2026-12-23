package com.taimoor.urlshortener;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.taimoor.urlshortener.config.ShortenerProperties;

/**
 * URL Shortener + Analytics — Day 3 of the 30-day portfolio.
 *
 * Turns long links into short codes, redirects visitors, and records
 * analytics for every click: total clicks, clicks per day, top referrers,
 * device breakdown and country breakdown. Also generates QR codes.
 */
@SpringBootApplication
@EnableConfigurationProperties(ShortenerProperties.class)
public class UrlShortenerApplication {

    public static void main(String[] args) {
        SpringApplication.run(UrlShortenerApplication.class, args);
    }
}
