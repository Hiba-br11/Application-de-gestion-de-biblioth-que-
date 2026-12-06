package com.bibliotheque.dao;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.util.CsvUtils;
import com.bibliotheque.util.CsvUtils.LigneCsv;
import com.bibliotheque.util.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Accès aux fichiers du module Import / Export
 * (CSV à importer, CSV exportés, rapport d'erreurs).
 */
public class ImportExportDAO {

    public List<LigneCsv> lireCsv(Path fichier) throws BibliothequeException {
        if (fichier == null || !Files.exists(fichier)) {
            throw new BibliothequeException("Fichier introuvable : " + fichier);
        }
        try {
            return CsvUtils.lireAvecNumeros(fichier);
        } catch (IOException e) {
            Logger.erreur("Lecture impossible : " + fichier, e);
            throw new BibliothequeException("Impossible de lire le fichier " + fichier.getFileName(), e);
        }
    }

    public void ecrireCsv(Path fichier, String[] entete, List<String[]> lignes) throws BibliothequeException {
        try {
            CsvUtils.ecrire(fichier, entete, lignes);
        } catch (IOException e) {
            Logger.erreur("Écriture impossible : " + fichier, e);
            throw new BibliothequeException("Impossible d'écrire le fichier " + fichier.getFileName(), e);
        }
    }

    public void ecrireTexte(Path fichier, List<String> lignes) throws BibliothequeException {
        try {
            Path dossier = fichier.toAbsolutePath().getParent();
            if (dossier != null) {
                Files.createDirectories(dossier);
            }
            Files.write(fichier, lignes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Logger.erreur("Écriture impossible : " + fichier, e);
            throw new BibliothequeException("Impossible d'écrire le rapport " + fichier.getFileName(), e);
        }
    }
}
