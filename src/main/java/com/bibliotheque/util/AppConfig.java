package com.bibliotheque.util;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public final class AppConfig {
    private static final Path FICHIER = Paths.get("data", "config.properties");
    private static final Properties props = new Properties();

    static {
        charger();
    }

    private AppConfig() { }

    public static void charger() {
        props.setProperty("duree.emprunt.jours", "14");
        props.setProperty("max.emprunts", "3");
        props.setProperty("backups.conserves", "5");

        if (Files.exists(FICHIER)) {
            try (Reader r = Files.newBufferedReader(FICHIER, StandardCharsets.UTF_8)) {
                props.load(r);
            } catch (IOException e) {
                Logger.erreur("Lecture de config.properties impossible", e);
            }
        } else {
            sauvegarder();
        }
    }

    public static void sauvegarder() {
        try {
            Files.createDirectories(FICHIER.getParent());
            try (Writer w = Files.newBufferedWriter(FICHIER, StandardCharsets.UTF_8)) {
                props.store(w, "Configuration de l'application Bibliothèque");
            }
        } catch (IOException e) {
            Logger.erreur("Écriture de config.properties impossible", e);
        }
    }

    public static int getInt(String cle, int defaut) {
        try {
            return Integer.parseInt(props.getProperty(cle).trim());
        } catch (RuntimeException e) {
            return defaut;
        }
    }

    public static void set(String cle, String valeur) {
        props.setProperty(cle, valeur);
    }


    public static int getDureeEmpruntJours() { return getInt("duree.emprunt.jours", 14); }
    public static int getMaxEmprunts()       { return getInt("max.emprunts", 3); }
    public static int getBackupsConserves()  { return getInt("backups.conserves", 5); }

}
