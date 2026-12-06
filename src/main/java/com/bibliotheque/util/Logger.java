package com.bibliotheque.util;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class Logger {
    private static final Path FICHIER = Paths.get("logs", "app.log");
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Logger() { }

    public static void info(String message) {
        ecrire("INFO", message);
    }

    public static void erreur(String message, Throwable cause) {
        ecrire("ERREUR", message + (cause != null ? " : " + cause : ""));
    }
    public static void erreur(String message) {
        erreur(message, null);
    }

    private static synchronized void ecrire(String niveau, String message) {
        String ligne = LocalDateTime.now().format(FORMAT)
                + " [" + niveau + "] " + message + System.lineSeparator();
        try {
            Files.createDirectories(FICHIER.getParent());
            Files.writeString(FICHIER, ligne, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Impossible d'écrire dans le journal : " + e.getMessage());
        }
    }
}
