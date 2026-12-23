package com.taimoor.urlshortener.exception;

/** The requested custom alias is already taken. Maps to 409. */
public class AliasAlreadyExistsException extends RuntimeException {
    public AliasAlreadyExistsException(String alias) {
        super("The alias '" + alias + "' is already taken. Choose another one.");
    }
}
