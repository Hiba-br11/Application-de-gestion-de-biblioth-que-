package com.bibliotheque.model;

import java.util.Objects;

public class Livre {

    private String isbn;
    private String titre;
    private String auteur;
    private String categorie;
    private int annee;
    private int exemplairesTotal;
    private int exemplairesDisponibles;

    public Livre(String isbn, String titre, String auteur, String categorie,
                 int annee, int exemplairesTotal, int exemplairesDisponibles) {
        this.isbn = isbn;
        this.titre = titre;
        this.auteur = auteur;
        this.categorie = categorie;
        this.annee = annee;
        this.exemplairesTotal = exemplairesTotal;
        this.exemplairesDisponibles = exemplairesDisponibles;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getAuteur() {
        return auteur;
    }

    public void setAuteur(String auteur) {
        this.auteur = auteur;
    }

    public String getCategorie() {
        return categorie;
    }

    public void setCategorie(String categorie) {
        this.categorie = categorie;
    }

    public int getAnnee() {
        return annee;
    }

    public void setAnnee(int annee) {
        this.annee = annee;
    }

    public int getExemplairesTotal() {
        return exemplairesTotal;
    }

    public void setExemplairesTotal(int exemplairesTotal) {
        this.exemplairesTotal = exemplairesTotal;
    }

    public int getExemplairesDisponibles() {
        return exemplairesDisponibles;
    }

    public void setExemplairesDisponibles(int exemplairesDisponibles) {
        this.exemplairesDisponibles = exemplairesDisponibles;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Livre)) return false;
        Livre livre = (Livre) o;
        return Objects.equals(isbn, livre.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return isbn + " - " + titre;
    }
}