package com.bibliotheque.service;

import com.bibliotheque.dao.LivreDAO;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Livre;
import com.bibliotheque.util.Logger;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class LivreService implements ILivreService {

    private final LivreDAO livreDAO;

    public LivreService() {
        this(new LivreDAO());
    }

    public LivreService(LivreDAO livreDAO) {
        this.livreDAO = Objects.requireNonNull(livreDAO, "Le DAO des livres est obligatoire.");
    }

    @Override
    public Optional<Livre> trouverParIsbn(String isbn) throws BibliothequeException {
        if (isbn == null || isbn.isBlank()) {
            return Optional.empty();
        }
        return livreDAO.findByIsbn(isbn.trim());
    }

    @Override
    public List<Livre> listerTous() throws BibliothequeException {
        return livreDAO.findAll();
    }

    public void ajouter(Livre livre) throws BibliothequeException {
        Livre valide = valider(livre);
        if (trouverParIsbn(valide.getIsbn()).isPresent()) {
            throw new BibliothequeException("Un livre avec cet ISBN existe déjà.");
        }
        livreDAO.ajouter(valide);
        Logger.info("Livre ajouté : " + valide.getIsbn());
    }

    public void modifier(Livre livre) throws BibliothequeException {
        Livre valide = valider(livre);
        if (trouverParIsbn(valide.getIsbn()).isEmpty()) {
            throw new BibliothequeException("Livre introuvable.");
        }
        livreDAO.modifier(valide);
        Logger.info("Livre modifié : " + valide.getIsbn());
    }

    public void supprimer(String isbn) throws BibliothequeException {
        if (isbn == null || isbn.isBlank()) {
            throw new BibliothequeException("L'ISBN est obligatoire.");
        }
        Livre livre = trouverParIsbn(isbn)
                .orElseThrow(() -> new BibliothequeException("Livre introuvable."));
        if (livre.getExemplairesDisponibles() < livre.getExemplairesTotal()) {
            throw new BibliothequeException("Suppression impossible : des exemplaires de ce livre sont encore empruntés.");
        }
        livreDAO.supprimer(livre.getIsbn());
        Logger.info("Livre supprimé : " + livre.getIsbn());
    }

    @Override
    public void changerDisponibilite(String isbn, int delta) throws BibliothequeException {
        if (isbn == null || isbn.isBlank()) {
            throw new BibliothequeException("L'ISBN est obligatoire.");
        }
        Livre livre = trouverParIsbn(isbn)
                .orElseThrow(() -> new BibliothequeException("Livre introuvable."));
        int nouveauDispo = livre.getExemplairesDisponibles() + delta;
        if (nouveauDispo < 0) {
            throw new BibliothequeException("Aucun exemplaire disponible pour ce livre.");
        }
        if (nouveauDispo > livre.getExemplairesTotal()) {
            throw new BibliothequeException("Le nombre d'exemplaires disponibles ne peut pas dépasser le total.");
        }
        livre.setExemplairesDisponibles(nouveauDispo);
        livreDAO.modifier(livre);
        Logger.info("Disponibilité mise à jour pour " + livre.getIsbn() + " : " + nouveauDispo + "/" + livre.getExemplairesTotal());
    }

    private Livre valider(Livre livre) throws BibliothequeException {
        if (livre == null) {
            throw new BibliothequeException("Le livre est obligatoire.");
        }
        String isbn = nettoyer(livre.getIsbn());
        String titre = nettoyer(livre.getTitre());
        String auteur = nettoyer(livre.getAuteur());
        String categorie = nettoyer(livre.getCategorie());
        int annee = livre.getAnnee();
        int total = livre.getExemplairesTotal();
        int disponibles = livre.getExemplairesDisponibles();

        if (isbn.isEmpty()) {
            throw new BibliothequeException("L'ISBN est obligatoire.");
        }
        if (titre.isEmpty()) {
            throw new BibliothequeException("Le titre est obligatoire.");
        }
        if (auteur.isEmpty()) {
            throw new BibliothequeException("L'auteur est obligatoire.");
        }
        if (categorie.isEmpty()) {
            throw new BibliothequeException("La catégorie est obligatoire.");
        }
        if (annee < 0 || annee > 9999) {
            throw new BibliothequeException("L'année est invalide.");
        }
        if (total < 0) {
            throw new BibliothequeException("Le nombre total d'exemplaires est invalide.");
        }
        if (disponibles < 0 || disponibles > total) {
            throw new BibliothequeException("Le nombre d'exemplaires disponibles est invalide.");
        }

        return new Livre(isbn, titre, auteur, categorie, annee, total, disponibles);
    }

    private String nettoyer(String valeur) {
        return valeur == null ? "" : valeur.trim();
    }
}
