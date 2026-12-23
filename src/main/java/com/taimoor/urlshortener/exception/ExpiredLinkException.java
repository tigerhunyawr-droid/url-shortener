package com.taimoor.urlshortener.exception;

/** The link existed but its expiry date has passed. Maps to 410 Gone. */
public class ExpiredLinkException extends RuntimeException {
    public ExpiredLinkException(String code) {
        super("The short link '" + code + "' has expired.");
    }
}
