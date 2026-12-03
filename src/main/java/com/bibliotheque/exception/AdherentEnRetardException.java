package com.bibliotheque.exception;

/** Levée quand l'adhérent a un emprunt en retard et ne peut pas emprunter. */
public class AdherentEnRetardException extends BibliothequeException {

    public AdherentEnRetardException(String message) {
        super(message);
    }
}
