package com.bibliotheque.service;

import com.bibliotheque.model.Livre;

import java.util.ArrayList;
import java.util.List;

/**
 * Résultat d'un import : les livres ajoutés et les lignes refusées.
 */
public class RapportImport {

    /** Une ligne refusée avec la raison. */
    public static class Erreur {
        private final int ligne;
        private final String motif;

        public Erreur(int ligne, String motif) {
            this.ligne = ligne;
            this.motif = motif;
        }

        public int getLigne() {
            return ligne;
        }

        public String getMotif() {
            return motif;
        }

        @Override
        public String toString() {
            return "Ligne " + ligne + " : " + motif;
        }
    }

    private final String nomFichier;
    private final boolean simulation;
    private int lignesLues = 0;
    private final List<Livre> importes = new ArrayList<>();
    private final List<Erreur> erreurs = new ArrayList<>();

    public RapportImport(String nomFichier, boolean simulation) {
        this.nomFichier = nomFichier;
        this.simulation = simulation;
    }

    public void ajouterLigneLue() {
        lignesLues++;
    }

    public void ajouterImporte(Livre livre) {
        importes.add(livre);
    }

    public void ajouterErreur(int ligne, String motif) {
        erreurs.add(new Erreur(ligne, motif));
    }

    public String getNomFichier() {
        return nomFichier;
    }

    public boolean isSimulation() {
        return simulation;
    }

    public int getLignesLues() {
        return lignesLues;
    }

    public List<Livre> getImportes() {
        return importes;
    }

    public List<Erreur> getErreurs() {
        return erreurs;
    }

    public boolean aDesErreurs() {
        return !erreurs.isEmpty();
    }

    public String resume() {
        String mot = simulation ? "importables" : "importés";
        return lignesLues + " ligne(s) lue(s) : " + importes.size() + " livre(s) " + mot
                + ", " + erreurs.size() + " ligne(s) refusée(s).";
    }
}
