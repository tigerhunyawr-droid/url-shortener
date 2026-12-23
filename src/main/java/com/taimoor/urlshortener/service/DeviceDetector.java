package com.taimoor.urlshortener.service;

import com.taimoor.urlshortener.model.DeviceType;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Best-effort device classification from a User-Agent string. Deliberately
 * simple and dependency-free: bots first (they lie about everything else),
 * then tablets, then phones, then desktops.
 */
@Component
public class DeviceDetector {

    public DeviceType detect(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return DeviceType.UNKNOWN;
        }
        String ua = userAgent.toLowerCase(Locale.ROOT);
        if (ua.contains("bot") || ua.contains("crawler") || ua.contains("spider")
                || ua.contains("curl") || ua.contains("wget") || ua.contains("python-requests")
                || ua.contains("headless") || ua.contains("facebookexternalhit")) {
            return DeviceType.BOT;
        }
        // iPad reports "Mobile" too, so tablets are checked before phones.
        if (ua.contains("ipad") || ua.contains("tablet") || ua.contains("kindle")
                || ua.contains("playbook") || ua.contains("silk")) {
            return DeviceType.TABLET;
        }
        if (ua.contains("mobi") || ua.contains("android") || ua.contains("iphone")
                || ua.contains("ipod") || ua.contains("windows phone")) {
            return DeviceType.MOBILE;
        }
        if (ua.contains("windows") || ua.contains("macintosh") || ua.contains("linux")
                || ua.contains("x11") || ua.contains("cros")) {
            return DeviceType.DESKTOP;
        }
        return DeviceType.UNKNOWN;
    }
}
