package com.bibliotheque.service;

import com.bibliotheque.exception.BibliothequeException;

import java.util.Collections;
import java.util.List;

/**
 * Interface de liaison avec le module Emprunts.
 */
public interface EmpruntVerifier {

    boolean aDesEmpruntsEnCours(String numeroAdherent) throws BibliothequeException;

    boolean aUnRetard(String numeroAdherent) throws BibliothequeException;

    int nombreEmpruntsEnCours(String numeroAdherent) throws BibliothequeException;

    default List<String> listerHistorique(String numeroAdherent) throws BibliothequeException {
        return Collections.emptyList();
    }

    static EmpruntVerifier permissif() {
        return new EmpruntVerifier() {
            @Override public boolean aDesEmpruntsEnCours(String n) { return false; }
            @Override public boolean aUnRetard(String n) { return false; }
            @Override public int nombreEmpruntsEnCours(String n) { return 0; }
        };
    }
}