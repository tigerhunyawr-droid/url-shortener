package com.taimoor.urlshortener.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.taimoor.urlshortener.config.ShortenerProperties;
import org.junit.jupiter.api.Test;

class QrCodeServiceTest {

    private final QrCodeService qrCodes = new QrCodeService(new ShortenerProperties());

    @Test
    void generatesPngWithPngMagicBytes() {
        byte[] png = qrCodes.generatePng("http://localhost:8080/abc123");
        assertTrue(png.length > 100, "QR PNG should not be tiny, got " + png.length + " bytes");
        // PNG signature: 89 50 4E 47 0D 0A 1A 0A
        assertArrayEquals(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A},
                new byte[]{png[0], png[1], png[2], png[3], png[4], png[5], png[6], png[7]});
    }

    @Test
    void sameContentProducesSameImage() {
        assertArrayEquals(qrCodes.generatePng("http://localhost:8080/abc123"),
                qrCodes.generatePng("http://localhost:8080/abc123"));
    }

    @Test
    void differentContentProducesDifferentImage() {
        byte[] first = qrCodes.generatePng("http://localhost:8080/abc123");
        byte[] second = qrCodes.generatePng("http://localhost:8080/xyz789");
        boolean same = first.length == second.length;
        if (same) {
            for (int i = 0; i < first.length; i++) {
                if (first[i] != second[i]) {
                    same = false;
                    break;
                }
            }
        }
        assertTrue(!same, "different URLs must produce different QR codes");
    }

    @Test
    void rejectsBlankContent() {
        assertThrows(IllegalArgumentException.class, () -> qrCodes.generatePng("  "));
    }

    @Test
    void rejectsOutOfRangeSize() {
        assertThrows(IllegalArgumentException.class, () -> qrCodes.generatePng("http://x.co/a", 10));
        assertThrows(IllegalArgumentException.class, () -> qrCodes.generatePng("http://x.co/a", 2048));
    }
}
