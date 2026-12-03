package com.bibliotheque.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Un emprunt relie un adhérent à un livre.
 * dateRetourReelle vaut null tant que le livre n'est pas rendu.
 */
public class Emprunt {

    private final int id;
    private final String isbnLivre;
    private final String numeroAdherent;
    private final LocalDate dateEmprunt;
    private final LocalDate dateRetourPrevue;
    private LocalDate dateRetourReelle;

    public Emprunt(int id, String isbnLivre, String numeroAdherent,
                   LocalDate dateEmprunt, LocalDate dateRetourPrevue, LocalDate dateRetourReelle) {
        this.id = id;
        this.isbnLivre = isbnLivre;
        this.numeroAdherent = numeroAdherent;
        this.dateEmprunt = dateEmprunt;
        this.dateRetourPrevue = dateRetourPrevue;
        this.dateRetourReelle = dateRetourReelle;
    }

    public int getId() { return id; }
    public String getIsbnLivre() { return isbnLivre; }
    public String getNumeroAdherent() { return numeroAdherent; }
    public LocalDate getDateEmprunt() { return dateEmprunt; }
    public LocalDate getDateRetourPrevue() { return dateRetourPrevue; }
    public LocalDate getDateRetourReelle() { return dateRetourReelle; }

    public void setDateRetourReelle(LocalDate dateRetourReelle) {
        this.dateRetourReelle = dateRetourReelle;
    }

    /** @return true si le livre a été rendu. */
    public boolean estRendu() {
        return dateRetourReelle != null;
    }

    /** @return true si non rendu et date prévue dépassée à la date donnée. */
    public boolean estEnRetard(LocalDate aujourdhui) {
        return !estRendu() && aujourdhui.isAfter(dateRetourPrevue);
    }

    /** @return nombre de jours de retard (0 si pas en retard). */
    public long joursDeRetard(LocalDate aujourdhui) {
        return estEnRetard(aujourdhui) ? ChronoUnit.DAYS.between(dateRetourPrevue, aujourdhui) : 0;
    }
}
