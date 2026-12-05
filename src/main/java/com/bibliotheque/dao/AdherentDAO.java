package com.bibliotheque.dao;

import com.bibliotheque.exception.AdherentException;
import com.bibliotheque.model.Adherent;
import com.bibliotheque.util.CsvUtils;
import com.bibliotheque.util.Logger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * DAO responsable de la lecture et de l'écriture du fichier CSV des adhérents.
 */
public class AdherentDAO {

    private static final String HEADER = "numero;nom;prenom;email;telephone;dateInscription";
    public static final Path CHEMIN_DEFAUT = Paths.get("data", "adherents.csv");

    private final Path fichier;

    public AdherentDAO() throws AdherentException {
        this(CHEMIN_DEFAUT);
    }

    public AdherentDAO(Path fichier) throws AdherentException {
        this.fichier = Objects.requireNonNull(fichier, "Le chemin du fichier est obligatoire.");
        initialiserFichier();
    }

    private void initialiserFichier() throws AdherentException {
        try {
            Path parent = fichier.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (Files.notExists(fichier)) {
                Files.writeString(fichier, HEADER + System.lineSeparator(),
                        StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            }
        } catch (IOException e) {
            Logger.erreur("Impossible d'initialiser le fichier des adhérents", e);
            throw new AdherentException("Impossible d'initialiser le fichier des adhérents.", e);
        }
    }

    public synchronized List<Adherent> findAll() throws AdherentException {
        if (Files.notExists(fichier)) {
            initialiserFichier();
            return new ArrayList<>();
        }

        List<Adherent> adherents = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // ignorer l'en-tête
            int numeroLigne = 1;
            while ((line = reader.readLine()) != null) {
                numeroLigne++;
                if (line.isBlank()) continue;
                try {
                    List<String> c = CsvUtils.parseLine(line);
                    if (c.size() != 6) {
                        throw new IllegalArgumentException("6 colonnes attendues");
                    }
                    adherents.add(new Adherent(
                            c.get(0), c.get(1), c.get(2), c.get(3), c.get(4),
                            LocalDate.parse(c.get(5))
                    ));
                } catch (RuntimeException ex) {
                    Logger.erreur("Ligne adhérent " + numeroLigne + " ignorée", ex);
                }
            }
        } catch (IOException e) {
            Logger.erreur("Erreur de lecture des adhérents", e);
            throw new AdherentException("Impossible de lire le fichier des adhérents.", e);
        }
        return adherents;
    }

    public synchronized Optional<Adherent> findByNumero(String numero) throws AdherentException {
        if (numero == null) return Optional.empty();
        return findAll().stream()
                .filter(a -> Objects.equals(a.getNumero(), numero))
                .findFirst();
    }

    public synchronized void ajouter(Adherent adherent) throws AdherentException {
        List<Adherent> all = findAll();
        if (all.stream().anyMatch(x -> Objects.equals(x.getNumero(), adherent.getNumero()))) {
            throw new AdherentException("Ce numéro d'adhérent existe déjà.");
        }
        all.add(adherent);
        ecrireTous(all);
    }

    public synchronized void modifier(Adherent adherent) throws AdherentException {
        List<Adherent> all = findAll();
        int index = -1;
        for (int i = 0; i < all.size(); i++) {
            if (Objects.equals(all.get(i).getNumero(), adherent.getNumero())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new AdherentException("Adhérent introuvable.");
        }
        all.set(index, adherent);
        ecrireTous(all);
    }

    public synchronized void supprimer(String numero) throws AdherentException {
        List<Adherent> all = findAll();
        boolean supprime = all.removeIf(a -> Objects.equals(a.getNumero(), numero));
        if (!supprime) {
            throw new AdherentException("Adhérent introuvable.");
        }
        ecrireTous(all);
    }

    private void ecrireTous(List<Adherent> adherents) throws AdherentException {
        Path temp = fichier.resolveSibling(fichier.getFileName() + ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(HEADER);
                writer.newLine();
                for (Adherent a : adherents) {
                    writer.write(CsvUtils.join(
                            a.getNumero(),
                            a.getNom(),
                            a.getPrenom(),
                            a.getEmail(),
                            a.getTelephone(),
                            a.getDateInscription().toString()
                    ));
                    writer.newLine();
                }
            }
            Files.move(temp, fichier, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) { }
            Logger.erreur("Erreur d'écriture des adhérents", e);
            throw new AdherentException("Impossible d'enregistrer le fichier des adhérents.", e);
        }
    }
}