package com.bibliotheque.service;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.util.AppConfig;
import com.bibliotheque.util.Logger;

/** Sauvegarde, restauration et nettoyage des fichiers de data/ (module 5.6). */
public class BackupService {

    private final Path dataDir;
    private final Path backupsDir;

    public BackupService() {
        this(Paths.get("data"), Paths.get("backups"));
    }

    public BackupService(Path dataDir, Path backupsDir) {
        this.dataDir = dataDir;
        this.backupsDir = backupsDir;
    }

    
    public Path creerSauvegarde() throws BibliothequeException {
        String nom = "backup_" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".zip";
        Path zip = backupsDir.resolve(nom);
        try {
            Files.createDirectories(backupsDir);
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip));
                 Stream<Path> fichiers = Files.list(dataDir)) {
                for (Path f : (Iterable<Path>) fichiers.filter(Files::isRegularFile)::iterator) {
                    zos.putNextEntry(new ZipEntry(f.getFileName().toString()));
                    Files.copy(f, zos);
                    zos.closeEntry();
                }
            }
            Logger.info("Sauvegarde créée : " + zip.getFileName());
            return zip;
        } catch (IOException e) {
        	Logger.erreur("Échec de la sauvegarde", e);
            throw new BibliothequeException("Impossible de créer la sauvegarde");
        }
    }

    /** Liste les .zip de backups/, du plus récent au plus ancien */
    public List<Path> listerSauvegardes() throws BibliothequeException {
        if (!Files.exists(backupsDir)) return new ArrayList<>();
        try (Stream<Path> s = Files.list(backupsDir)) {
            List<Path> liste = new ArrayList<>(s
                    .filter(p -> p.getFileName().toString().endsWith(".zip"))
                    .toList());
            liste.sort(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed());
            return liste;
        } catch (IOException e) {
        	Logger.erreur("Lecture des sauvegardes impossible", e);
            throw new BibliothequeException("Impossible de lister les sauvegardes");
        }
    }
    /** Garde uniquement les N dernières sauvegardes */
    public void nettoyerAnciennes() throws BibliothequeException {
        nettoyerAnciennes(AppConfig.getBackupsConserves());
    }

    /** Version avec N en paramètre  */
    public void nettoyerAnciennes(int aConserver) throws BibliothequeException {
        List<Path> sauvegardes = listerSauvegardes(); // du plus récent au plus ancien
        for (int i = aConserver; i < sauvegardes.size(); i++) {
            try {
                Files.deleteIfExists(sauvegardes.get(i));
                Logger.info("Ancienne sauvegarde supprimée : " + sauvegardes.get(i).getFileName());
            } catch (IOException e) {
                Logger.erreur("Suppression impossible : " + sauvegardes.get(i).getFileName(), e);
                throw new BibliothequeException("Impossible de supprimer une ancienne sauvegarde", e);
            }
        }
    }
    
    /** Remplace le contenu de data/ par celui du zip */
    public void restaurer(Path zip) throws BibliothequeException {
        if (zip == null || !Files.exists(zip)) {
            throw new BibliothequeException("Fichier de sauvegarde introuvable");
        }
        Path dataReel = dataDir.toAbsolutePath().normalize();
        try {
            Files.createDirectories(dataDir);
            try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zip))) {
                ZipEntry entree;
                while ((entree = zis.getNextEntry()) != null) {
                    Path cible = dataReel.resolve(entree.getName()).normalize();
                    if (!cible.startsWith(dataReel)) {
                        throw new BibliothequeException("Archive invalide");
                    }
                    if (entree.isDirectory()) continue;
                    Path tmp = Paths.get(cible.toString() + ".tmp");
                    Files.copy(zis, tmp, StandardCopyOption.REPLACE_EXISTING);
                    Files.move(tmp, cible, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Logger.info("Restauration effectuée depuis : " + zip.getFileName());
        } catch (IOException e) {
            Logger.erreur("Échec de la restauration", e);
            throw new BibliothequeException("Impossible de restaurer la sauvegarde", e);
        }
    }
    /** La sauvegarde la plus récente, ou vide s'il n'y en a aucune. */
    public Optional<Path> derniereSauvegarde() throws BibliothequeException {
        List<Path> liste = listerSauvegardes(); // triée du plus récent au plus ancien
        return liste.isEmpty() ? Optional.empty() : Optional.of(liste.get(0));
    }

    /** Vrai si les 3 fichiers de données existent et ne sont pas vides. */
    public boolean donneesPresentes() {
        for (String nom : new String[] {"livres.csv", "adherents.csv", "emprunts.csv"}) {
            Path f = dataDir.resolve(nom);
            try {
                if (!Files.exists(f) || Files.size(f) == 0) {
                    return false;
                }
            } catch (IOException e) {
                Logger.erreur("Vérification impossible : " + nom, e);
                return false;
            }
        }
        return true;
    }
    }