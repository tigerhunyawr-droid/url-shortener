package com.taimoor.urlshortener.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.taimoor.urlshortener.config.ShortenerProperties;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * QR codes for short links (ZXing). A phone camera pointed at the code
 * opens the short link, which then redirects and records the click like
 * any other visit.
 */
@Service
public class QrCodeService {

    private final ShortenerProperties properties;

    public QrCodeService(ShortenerProperties properties) {
        this.properties = properties;
    }

    /** Renders {@code content} as a black-on-white PNG image. */
    public byte[] generatePng(String content) {
        return generatePng(content, properties.getQrSize());
    }

    public byte[] generatePng(String content, int size) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("QR code content must not be blank.");
        }
        if (size < 64 || size > 1024) {
            throw new IllegalArgumentException("QR code size must be between 64 and 1024.");
        }
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        // M (15%) survives a smudged printout while keeping the code small.
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 1);
        try {
            BitMatrix matrix = new QRCodeWriter()
                    .encode(content, BarcodeFormat.QR_CODE, size, size, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Failed to generate QR code.", e);
        }
    }
}
