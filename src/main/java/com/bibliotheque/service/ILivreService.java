package com.bibliotheque.service;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Livre;

import java.util.List;
import java.util.Optional;

/** Contrat utilisé par EmpruntService (LivreService d'Eya doit l'implémenter). */
public interface ILivreService {

    Optional<Livre> trouverParIsbn(String isbn) throws BibliothequeException;

    List<Livre> listerTous() throws BibliothequeException;

    /** delta = -1 à l'emprunt, +1 au retour ; refuse un résultat négatif ou supérieur au total. */
    void changerDisponibilite(String isbn, int delta) throws BibliothequeException;
}
