package com.bibliotheque.dao;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Livre;
import com.bibliotheque.util.Logger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class LivreDAO {

    private static final String HEADER = "isbn;titre;auteur;categorie;annee;exemplairesTotal;exemplairesDisponibles";
    private static final int COLONNES = 7;

    private final Path fichier;

    public LivreDAO() {
        this(Paths.get("data", "livres.csv"));
    }

    public LivreDAO(Path fichier) {
        this.fichier = Objects.requireNonNull(fichier, "Le chemin du fichier est obligatoire.");
    }

    public synchronized List<Livre> findAll() throws BibliothequeException {
        initialiserFichier();
        List<Livre> livres = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
            String ligne = reader.readLine(); // en-tête
            int numeroLigne = 1;
            if (ligne == null) {
                return livres;
            }
            while ((ligne = reader.readLine()) != null) {
                numeroLigne++;
                if (ligne.isBlank()) {
                    continue;
                }
                livres.add(parserLigne(ligne, numeroLigne));
            }
        } catch (IOException e) {
            Logger.erreur("Erreur de lecture du fichier des livres", e);
            throw new BibliothequeException("Impossible de lire le fichier des livres.", e);
        }
        return livres;
    }

    public synchronized Optional<Livre> findByIsbn(String isbn) throws BibliothequeException {
        if (isbn == null) {
            return Optional.empty();
        }
        String recherche = isbn.trim();
        return findAll().stream()
                .filter(l -> Objects.equals(l.getIsbn(), recherche))
                .findFirst();
    }

    public synchronized void ajouter(Livre livre) throws BibliothequeException {
        Objects.requireNonNull(livre, "Le livre est obligatoire.");
        List<Livre> livres = findAll();
        if (livres.stream().anyMatch(l -> Objects.equals(l.getIsbn(), livre.getIsbn()))) {
            throw new BibliothequeException("Ce code ISBN existe déjà.");
        }
        livres.add(copie(livre));
        ecrireTous(livres);
    }

    public synchronized void modifier(Livre livre) throws BibliothequeException {
        Objects.requireNonNull(livre, "Le livre est obligatoire.");
        List<Livre> livres = findAll();
        int index = -1;
        for (int i = 0; i < livres.size(); i++) {
            if (Objects.equals(livres.get(i).getIsbn(), livre.getIsbn())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new BibliothequeException("Livre introuvable.");
        }
        livres.set(index, copie(livre));
        ecrireTous(livres);
    }

    public synchronized void supprimer(String isbn) throws BibliothequeException {
        if (isbn == null || isbn.isBlank()) {
            throw new BibliothequeException("L'ISBN est obligatoire.");
        }
        List<Livre> livres = findAll();
        boolean supprime = livres.removeIf(l -> Objects.equals(l.getIsbn(), isbn.trim()));
        if (!supprime) {
            throw new BibliothequeException("Livre introuvable.");
        }
        ecrireTous(livres);
    }

    private void initialiserFichier() throws BibliothequeException {
        try {
            Path parent = fichier.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (Files.notExists(fichier)) {
                Files.writeString(fichier, HEADER + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            }
        } catch (IOException e) {
            Logger.erreur("Impossible d'initialiser le fichier des livres", e);
            throw new BibliothequeException("Impossible d'initialiser le fichier des livres.", e);
        }
    }

    private Livre parserLigne(String ligne, int numeroLigne) throws BibliothequeException {
        String[] colonnes = ligne.split(";", -1);
        if (colonnes.length != COLONNES) {
            throw new BibliothequeException("Ligne " + numeroLigne + " invalide dans le fichier des livres : "
                    + COLONNES + " colonnes attendues.");
        }
        try {
            String isbn = nettoyer(colonnes[0]);
            String titre = nettoyer(colonnes[1]);
            String auteur = nettoyer(colonnes[2]);
            String categorie = nettoyer(colonnes[3]);
            int annee = Integer.parseInt(colonnes[4].trim());
            int exemplairesTotal = Integer.parseInt(colonnes[5].trim());
            int exemplairesDisponibles = Integer.parseInt(colonnes[6].trim());
            if (isbn.isEmpty()) {
                throw new IllegalArgumentException("ISBN vide");
            }
            return new Livre(isbn, titre, auteur, categorie, annee, exemplairesTotal, exemplairesDisponibles);
        } catch (RuntimeException e) {
            Logger.erreur("Ligne livre " + numeroLigne + " invalide", e);
            throw new BibliothequeException("Données invalides dans le fichier des livres (ligne " + numeroLigne + ").", e);
        }
    }

    private void ecrireTous(List<Livre> livres) throws BibliothequeException {
        Path parent = fichier.toAbsolutePath().getParent();
        Path temp = (parent != null ? parent.resolve(fichier.getFileName() + ".tmp") : Paths.get(fichier.getFileName() + ".tmp"));
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                writer.write(HEADER);
                writer.newLine();
                for (Livre livre : livres) {
                    writer.write(serialiser(livre));
                    writer.newLine();
                }
            }
            Files.move(temp, fichier, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // nettoyage best-effort
            }
            Logger.erreur("Erreur d'écriture du fichier des livres", e);
            throw new BibliothequeException("Impossible d'enregistrer le fichier des livres.", e);
        }
    }

    private String serialiser(Livre livre) {
        return String.join(";",
                echapper(livre.getIsbn()),
                echapper(livre.getTitre()),
                echapper(livre.getAuteur()),
                echapper(livre.getCategorie()),
                String.valueOf(livre.getAnnee()),
                String.valueOf(livre.getExemplairesTotal()),
                String.valueOf(livre.getExemplairesDisponibles()));
    }

    private String echapper(String valeur) {
        return valeur == null ? "" : valeur.replace("\r", " ").replace("\n", " ").replace(";", ",").trim();
    }

    private String nettoyer(String valeur) {
        return valeur == null ? "" : valeur.trim();
    }

    private Livre copie(Livre livre) {
        return new Livre(livre.getIsbn(), livre.getTitre(), livre.getAuteur(), livre.getCategorie(),
                livre.getAnnee(), livre.getExemplairesTotal(), livre.getExemplairesDisponibles());
    }
}
