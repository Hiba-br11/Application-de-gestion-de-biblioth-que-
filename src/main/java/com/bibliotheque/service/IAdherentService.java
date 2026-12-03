package com.bibliotheque.service;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Adherent;

import java.util.List;
import java.util.Optional;

/** Contrat utilisé par EmpruntService (AdherentService de Meriem Chaabene doit l'implémenter). */
public interface IAdherentService {

    Optional<Adherent> trouverParNumero(String numero) throws BibliothequeException;

    List<Adherent> listerTous() throws BibliothequeException;
}
