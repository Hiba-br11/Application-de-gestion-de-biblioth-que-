package com.bibliotheque.dao;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Emprunt;
import com.bibliotheque.util.CsvUtils;
import com.bibliotheque.util.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès au fichier emprunts.csv. Pas de cache : chaque appel relit le fichier,
 * et l'écriture réécrit tout le fichier (écriture sûre assurée par CsvUtils).
 */
public class EmpruntDAO {

    private static final String[] ENTETE = {
        "id", "isbnLivre", "numeroAdherent", "dateEmprunt", "dateRetourPrevue", "dateRetourReelle"
    };

    private final Path fichier;

    public EmpruntDAO() {
        this(Paths.get("data", "emprunts.csv"));
    }

    /** Constructeur pour les tests (dossier temporaire). */
    public EmpruntDAO(Path fichier) {
        this.fichier = fichier;
    }

    public List<Emprunt> lireTous() throws BibliothequeException {
        List<Emprunt> resultat = new ArrayList<>();
        if (!Files.exists(fichier)) {
            return resultat;
        }
        try {
            List<String[]> lignes = CsvUtils.lire(fichier);
            int numeroLigne = 1; // l'en-tête est la ligne 1
            for (String[] colonnes : lignes) {
                numeroLigne++;
                try {
                    resultat.add(parser(colonnes));
                } catch (RuntimeException e) {
                    Logger.erreur("emprunts.csv ligne " + numeroLigne + " ignorée : " + e.getMessage());
                }
            }
        } catch (IOException e) {
            Logger.erreur("Lecture de emprunts.csv impossible : " + e.getMessage());
            throw new BibliothequeException("Impossible de lire le fichier des emprunts.", e);
        }
        return resultat;
    }

    public void ecrireTous(List<Emprunt> emprunts) throws BibliothequeException {
        List<String[]> lignes = new ArrayList<>();
        for (Emprunt e : emprunts) {
            lignes.add(new String[] {
                String.valueOf(e.getId()),
                e.getIsbnLivre(),
                e.getNumeroAdherent(),
                e.getDateEmprunt().toString(),
                e.getDateRetourPrevue().toString(),
                e.getDateRetourReelle() == null ? "" : e.getDateRetourReelle().toString()
            });
        }
        try {
            Path dossier = fichier.getParent();
            if (dossier != null) {
                Files.createDirectories(dossier);
            }
            CsvUtils.ecrire(fichier, ENTETE, lignes);
        } catch (IOException e) {
            Logger.erreur("Écriture de emprunts.csv impossible : " + e.getMessage());
            throw new BibliothequeException("Impossible d'enregistrer les emprunts.", e);
        }
    }

    private Emprunt parser(String[] c) {
        if (c.length < 5) {
            throw new IllegalArgumentException("ligne mal formée (" + c.length + " colonnes)");
        }
        LocalDate reelle = (c.length > 5 && !c[5].isBlank()) ? LocalDate.parse(c[5].trim()) : null;
        return new Emprunt(
            Integer.parseInt(c[0].trim()),
            c[1].trim(),
            c[2].trim(),
            LocalDate.parse(c[3].trim()),
            LocalDate.parse(c[4].trim()),
            reelle);
    }
}
