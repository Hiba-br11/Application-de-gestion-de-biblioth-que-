package com.bibliotheque.exception;

/** Levée quand l'adhérent a atteint le nombre maximal d'emprunts simultanés. */
public class LimiteEmpruntsException extends BibliothequeException {

    public LimiteEmpruntsException(String message) {
        super(message);
    }
}
