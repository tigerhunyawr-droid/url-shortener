package com.taimoor.urlshortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.taimoor.urlshortener.model.DeviceType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DeviceDetectorTest {

    private final DeviceDetector detector = new DeviceDetector();

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
            Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 | DESKTOP
            Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 | DESKTOP
            Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 | DESKTOP
            Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 | MOBILE
            Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 Chrome/118.0 Mobile Safari/537.36 | MOBILE
            Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1.15 | TABLET
            Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html) | BOT
            curl/8.0 | BOT
            SomeUnknownAgent/1.0 | UNKNOWN
            """)
    void classifiesUserAgents(String userAgent, DeviceType expected) {
        assertEquals(expected, detector.detect(userAgent));
    }

    @Test
    void nullAndBlankAreUnknown() {
        assertEquals(DeviceType.UNKNOWN, detector.detect(null));
        assertEquals(DeviceType.UNKNOWN, detector.detect("   "));
    }

    @Test
    void botWinsOverMobileKeywords() {
        // A bot UA that also mentions Android must still be a bot.
        assertEquals(DeviceType.BOT,
                detector.detect("Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (compatible; bingbot/2.0)"));
    }
}
