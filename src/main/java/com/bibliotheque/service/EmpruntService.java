package com.bibliotheque.service;

import com.bibliotheque.dao.EmpruntDAO;
import com.bibliotheque.exception.AdherentEnRetardException;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.exception.LimiteEmpruntsException;
import com.bibliotheque.exception.LivreIndisponibleException;
import com.bibliotheque.model.Emprunt;
import com.bibliotheque.model.Livre;
import com.bibliotheque.util.AppConfig;
import com.bibliotheque.util.Logger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Règles de gestion des emprunts et retours. Aucune classe JavaFX ici. */
public class EmpruntService {

    private final EmpruntDAO dao;
    private final ILivreService livreService;
    private final IAdherentService adherentService;
    private final IntSupplier dureeJours;
    private final IntSupplier maxEmprunts;
    private final Supplier<LocalDate> horloge;

    /** Constructeur de production : durée et maximum lus dans AppConfig. */
    public EmpruntService(EmpruntDAO dao, ILivreService livreService, IAdherentService adherentService) {
        this(dao, livreService, adherentService,
             AppConfig::getDureeEmpruntJours, AppConfig::getMaxEmprunts, LocalDate::now);
    }

    /** Constructeur complet (tests : durée, maximum et date du jour injectables). */
    public EmpruntService(EmpruntDAO dao, ILivreService livreService, IAdherentService adherentService,
                          IntSupplier dureeJours, IntSupplier maxEmprunts, Supplier<LocalDate> horloge) {
        this.dao = dao;
        this.livreService = livreService;
        this.adherentService = adherentService;
        this.dureeJours = dureeJours;
        this.maxEmprunts = maxEmprunts;
        this.horloge = horloge;
    }

    public Emprunt enregistrerEmprunt(String isbn, String numeroAdherent) throws BibliothequeException {
        if (adherentService.trouverParNumero(numeroAdherent).isEmpty()) {
            throw new BibliothequeException("Adhérent introuvable : " + numeroAdherent);
        }
        Livre livre = livreService.trouverParIsbn(isbn)
            .orElseThrow(() -> new BibliothequeException("Livre introuvable : " + isbn));

        LocalDate aujourdhui = horloge.get();
        List<Emprunt> tous = dao.lireTous();
        List<Emprunt> enCoursAdherent = tous.stream()
            .filter(e -> !e.estRendu() && e.getNumeroAdherent().equals(numeroAdherent))
            .collect(Collectors.toList());

        if (enCoursAdherent.stream().anyMatch(e -> e.estEnRetard(aujourdhui))) {
            throw new AdherentEnRetardException(
                "L'adhérent " + numeroAdherent + " a un retard : il doit rendre son livre avant d'emprunter.");
        }
        if (enCoursAdherent.size() >= maxEmprunts.getAsInt()) {
            throw new LimiteEmpruntsException(
                "L'adhérent " + numeroAdherent + " a déjà atteint le maximum de "
                + maxEmprunts.getAsInt() + " emprunts simultanés.");
        }
        if (livre.getExemplairesDisponibles() <= 0) {
            throw new LivreIndisponibleException(
                "Aucun exemplaire disponible pour « " + livre.getTitre() + " ».");
        }

        Emprunt emprunt = new Emprunt(prochainId(tous), isbn, numeroAdherent,
            aujourdhui, aujourdhui.plusDays(dureeJours.getAsInt()), null);

        livreService.changerDisponibilite(isbn, -1);
        tous.add(emprunt);
        try {
            dao.ecrireTous(tous);
        } catch (BibliothequeException e) {
            annulerDisponibilite(isbn, +1);
            throw e;
        }
        Logger.info("Emprunt " + emprunt.getId() + " : livre " + isbn + " -> adhérent " + numeroAdherent);
        return emprunt;
    }

    public Emprunt enregistrerRetour(int idEmprunt) throws BibliothequeException {
        List<Emprunt> tous = dao.lireTous();
        Emprunt emprunt = tous.stream().filter(e -> e.getId() == idEmprunt).findFirst()
            .orElseThrow(() -> new BibliothequeException("Emprunt introuvable : " + idEmprunt));
        if (emprunt.estRendu()) {
            throw new BibliothequeException("Cet emprunt a déjà été rendu le " + emprunt.getDateRetourReelle() + ".");
        }

        livreService.changerDisponibilite(emprunt.getIsbnLivre(), +1);
        emprunt.setDateRetourReelle(horloge.get());
        try {
            dao.ecrireTous(tous);
        } catch (BibliothequeException e) {
            emprunt.setDateRetourReelle(null);
            annulerDisponibilite(emprunt.getIsbnLivre(), -1);
            throw e;
        }
        Logger.info("Retour de l'emprunt " + idEmprunt + " (livre " + emprunt.getIsbnLivre() + ")");
        return emprunt;
    }

    public List<Emprunt> listerTous() throws BibliothequeException {
        return dao.lireTous();
    }

    public List<Emprunt> listerEnCours() throws BibliothequeException {
        return dao.lireTous().stream().filter(e -> !e.estRendu()).collect(Collectors.toList());
    }

    public List<Emprunt> listerEnRetard() throws BibliothequeException {
        LocalDate aujourdhui = horloge.get();
        return dao.lireTous().stream().filter(e -> e.estEnRetard(aujourdhui)).collect(Collectors.toList());
    }

    /**
     * Historique filtré. Tout paramètre null est ignoré ; la période porte sur la date d'emprunt (bornes incluses).
     */
    public List<Emprunt> historique(String numeroAdherent, String isbn, LocalDate debut, LocalDate fin)
            throws BibliothequeException {
        return dao.lireTous().stream()
            .filter(e -> numeroAdherent == null || numeroAdherent.isBlank()
                         || e.getNumeroAdherent().equals(numeroAdherent.trim()))
            .filter(e -> isbn == null || isbn.isBlank() || e.getIsbnLivre().equals(isbn.trim()))
            .filter(e -> debut == null || !e.getDateEmprunt().isBefore(debut))
            .filter(e -> fin == null || !e.getDateEmprunt().isAfter(fin))
            .sorted(Comparator.comparingInt(Emprunt::getId).reversed())
            .collect(Collectors.toCollection(ArrayList::new));
    }

    private int prochainId(List<Emprunt> emprunts) {
        return emprunts.stream().mapToInt(Emprunt::getId).max().orElse(0) + 1;
    }

    /** Annulation de la modification de disponibilité si l'écriture du fichier échoue. */
    private void annulerDisponibilite(String isbn, int delta) {
        try {
            livreService.changerDisponibilite(isbn, delta);
        } catch (BibliothequeException ex) {
            Logger.erreur("Annulation de la disponibilité impossible pour " + isbn + " : " + ex.getMessage());
        }
    }
}
