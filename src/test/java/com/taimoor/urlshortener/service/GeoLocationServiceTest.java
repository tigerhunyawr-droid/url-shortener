package com.taimoor.urlshortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.taimoor.urlshortener.config.ShortenerProperties;
import org.junit.jupiter.api.Test;

class GeoLocationServiceTest {

    @Test
    void disabledByDefaultReturnsUnknown() {
        ShortenerProperties properties = new ShortenerProperties();
        GeoLocationService service = new GeoLocationService(properties);
        assertEquals("Unknown", service.lookupCountry("8.8.8.8"));
    }

    @Test
    void privateAddressesAreLocalWithoutAnyLookup() {
        ShortenerProperties properties = new ShortenerProperties();
        properties.getGeoip().setEnabled(true); // even enabled, no HTTP for private IPs
        GeoLocationService service = new GeoLocationService(properties);
        assertEquals("Local", service.lookupCountry("127.0.0.1"));
        assertEquals("Local", service.lookupCountry("192.168.1.10"));
        assertEquals("Local", service.lookupCountry("10.0.0.5"));
        assertEquals("Local", service.lookupCountry("172.20.4.9"));
    }

    @Test
    void nullAndBlankAreUnknown() {
        GeoLocationService service = new GeoLocationService(new ShortenerProperties());
        assertEquals("Unknown", service.lookupCountry(null));
        assertEquals("Unknown", service.lookupCountry("   "));
    }
}
