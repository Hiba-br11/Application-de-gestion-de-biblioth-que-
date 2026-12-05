package com.bibliotheque.exception;

/**
 * Exception métier levée par le module Adhérents.
 */
public class AdherentException extends BibliothequeException {

    public AdherentException(String message) {
        super(message);
    }

    public AdherentException(String message, Throwable cause) {
        super(message, cause);
    }
}