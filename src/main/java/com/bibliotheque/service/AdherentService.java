package com.bibliotheque.service;

import com.bibliotheque.dao.AdherentDAO;
import com.bibliotheque.exception.AdherentException;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Adherent;
import com.bibliotheque.util.AppConfig;
import com.bibliotheque.util.Logger;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Service contenant les règles métier du module Adhérents.
 */
public class AdherentService implements IAdherentService {

    private final AdherentDAO dao;
    private final EmpruntVerifier empruntVerifier;
    private final Integer maxEmpruntsTest; // null => utilise AppConfig.getMaxEmprunts()

    public AdherentService() throws AdherentException {
        this(new AdherentDAO());
    }

    public AdherentService(AdherentDAO dao) {
        this(dao, EmpruntVerifier.permissif(), null);
    }

    public AdherentService(AdherentDAO dao, EmpruntVerifier empruntVerifier) {
        this(dao, empruntVerifier, null);
    }

    public AdherentService(AdherentDAO dao, EmpruntVerifier empruntVerifier, Integer maxEmpruntsTest) {
        this.dao = Objects.requireNonNull(dao, "Le DAO est obligatoire.");
        this.empruntVerifier = Objects.requireNonNull(empruntVerifier, "Le vérificateur est obligatoire.");
        if (maxEmpruntsTest != null && maxEmpruntsTest < 1) {
            throw new IllegalArgumentException("Le maximum d'emprunts doit être positif.");
        }
        this.maxEmpruntsTest = maxEmpruntsTest;
    }

    @Override
    public Optional<Adherent> trouverParNumero(String numero) throws AdherentException {
        if (vide(numero)) return Optional.empty();
        return dao.findByNumero(numero.trim());
    }

    @Override
    public List<Adherent> listerTous() throws AdherentException {
        return dao.findAll();
    }

    public void ajouter(Adherent a) throws AdherentException {
        Adherent valide = validerEtNormaliser(a);
        if (dao.findByNumero(valide.getNumero()).isPresent()) {
            throw new AdherentException("Ce numéro d'adhérent existe déjà.");
        }
        dao.ajouter(valide);
        Logger.info("Adhérent ajouté : " + valide.getNumero());
    }

    public void modifier(Adherent a) throws AdherentException {
        Adherent valide = validerEtNormaliser(a);
        if (dao.findByNumero(valide.getNumero()).isEmpty()) {
            throw new AdherentException("Adhérent introuvable.");
        }
        dao.modifier(valide);
        Logger.info("Adhérent modifié : " + valide.getNumero());
    }

    public void supprimer(String numero) throws AdherentException {
        if (vide(numero)) {
            throw new AdherentException("Le numéro d'adhérent est obligatoire.");
        }
        String num = numero.trim();
        if (dao.findByNumero(num).isEmpty()) {
            throw new AdherentException("Adhérent introuvable.");
        }
        try {
            if (empruntVerifier.aDesEmpruntsEnCours(num)) {
                throw new AdherentException("Suppression impossible : cet adhérent a des emprunts en cours.");
            }
        } catch (BibliothequeException e) {
            throw new AdherentException("Impossible de vérifier les emprunts en cours.", e);
        }
        dao.supprimer(num);
        Logger.info("Adhérent supprimé : " + num);
    }

    public List<Adherent> rechercher(String motCle) throws AdherentException {
        String q = motCle == null ? "" : motCle.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return dao.findAll();
        }
        return dao.findAll().stream()
                .filter(a -> contient(a.getNumero(), q)
                        || contient(a.getNom(), q)
                        || contient(a.getPrenom(), q)
                        || contient(a.getEmail(), q)
                        || contient(a.getTelephone(), q))
                .toList();
    }

    public void verifierDroitEmprunt(String numero) throws AdherentException {
        Adherent adherent = trouverParNumero(numero)
                .orElseThrow(() -> new AdherentException("Adhérent introuvable."));
        try {
            if (empruntVerifier.aUnRetard(adherent.getNumero())) {
                throw new AdherentException("Emprunt refusé : l'adhérent a un retard.");
            }
            int max = maxEmpruntsTest != null ? maxEmpruntsTest : AppConfig.getMaxEmprunts();
            if (empruntVerifier.nombreEmpruntsEnCours(adherent.getNumero()) >= max) {
                throw new AdherentException("Emprunt refusé : limite de " + max + " emprunts atteinte.");
            }
        } catch (BibliothequeException e) {
            throw new AdherentException("Impossible de vérifier le droit d'emprunt.", e);
        }
    }

    public int getNombreEmpruntsEnCours(String numero) throws AdherentException {
        try {
            return empruntVerifier.nombreEmpruntsEnCours(numero);
        } catch (BibliothequeException e) {
            throw new AdherentException("Impossible de lire le nombre d'emprunts en cours.", e);
        }
    }

    public boolean aUnRetard(String numero) throws AdherentException {
        try {
            return empruntVerifier.aUnRetard(numero);
        } catch (BibliothequeException e) {
            throw new AdherentException("Impossible de vérifier les retards.", e);
        }
    }

    public List<String> getHistoriqueEmprunts(String numero) throws AdherentException {
        try {
            return empruntVerifier.listerHistorique(numero);
        } catch (BibliothequeException e) {
            throw new AdherentException("Impossible de charger l'historique des emprunts.", e);
        }
    }

    private Adherent validerEtNormaliser(Adherent a) throws AdherentException {
        if (a == null) throw new AdherentException("Adhérent obligatoire.");

        String numero = nettoyer(a.getNumero());
        String nom = nettoyer(a.getNom());
        String prenom = nettoyer(a.getPrenom());
        String email = nettoyer(a.getEmail());
        String telephone = nettoyer(a.getTelephone());
        LocalDate dateInscription = a.getDateInscription();

        if (numero.isEmpty() || nom.isEmpty() || prenom.isEmpty()) {
            throw new AdherentException("Le numéro, le nom et le prénom sont obligatoires.");
        }
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new AdherentException("Adresse e-mail invalide.");
        }
        if (!telephone.matches("\\d{8}")) {
            throw new AdherentException("Le numéro de téléphone doit contenir exactement 8 chiffres.");
        }
        if (dateInscription == null || dateInscription.isAfter(LocalDate.now())) {
            throw new AdherentException("Date d'inscription invalide.");
        }

        return new Adherent(numero, nom, prenom, email, telephone, dateInscription);
    }

    private boolean contient(String valeur, String q) {
        return valeur != null && valeur.toLowerCase(Locale.ROOT).contains(q);
    }

    private boolean vide(String s) {
        return s == null || s.isBlank();
    }

    private String nettoyer(String s) {
        return s == null ? "" : s.trim();
    }
}