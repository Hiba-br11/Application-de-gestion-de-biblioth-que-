package com.bibliotheque.service;

import java.util.Collections;
import java.util.List;

/**
 * Interface de liaison avec le module Emprunts (EmpruntService.listerEnCours / listerEnRetard).
 */
public interface EmpruntVerifier {

    boolean aDesEmpruntsEnCours(String numeroAdherent);

    boolean aUnRetard(String numeroAdherent);

    int nombreEmpruntsEnCours(String numeroAdherent);

    /**
     * Retourne les lignes d'historique des emprunts d'un adhérent (pour la fiche adhérent).
     */
    default List<String> listerHistorique(String numeroAdherent) {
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