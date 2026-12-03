package com.bibliotheque.exception;

/** Levée quand aucun exemplaire du livre n'est disponible. */
public class LivreIndisponibleException extends BibliothequeException {

    public LivreIndisponibleException(String message) {
        super(message);
    }
}
