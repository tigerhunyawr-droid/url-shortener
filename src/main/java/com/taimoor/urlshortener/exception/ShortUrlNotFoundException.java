package com.taimoor.urlshortener.exception;

/** No active short link exists for the requested code. Maps to 404. */
public class ShortUrlNotFoundException extends RuntimeException {
    public ShortUrlNotFoundException(String code) {
        super("No short link found for code '" + code + "'.");
    }
}
