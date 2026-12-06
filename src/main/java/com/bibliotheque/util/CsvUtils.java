package com.bibliotheque.util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Lecture et écriture des fichiers CSV (séparateur ; et encodage UTF-8).
 * Utilisée par tous les DAO.
 */
public class CsvUtils {

    public static final char SEPARATEUR = ';';

    private CsvUtils() {
    }

    /**
     * Lit un fichier CSV et renvoie les lignes sans l'en-tête.
     * Si le fichier n'existe pas, on renvoie une liste vide.
     */
    public static List<String[]> lire(Path fichier) throws IOException {
        List<String[]> resultat = new ArrayList<>();
        if (!Files.exists(fichier)) {
            return resultat;
        }
        List<LigneCsv> lignes = lireAvecNumeros(fichier);
        // la première ligne est l'en-tête, on la saute
        for (int i = 1; i < lignes.size(); i++) {
            resultat.add(lignes.get(i).getColonnes());
        }
        return resultat;
    }

    /**
     * Écrit tout le fichier : d'abord dans un fichier .tmp, puis on remplace l'ancien.
     * Comme ça, si l'écriture plante, l'ancien fichier n'est pas abîmé.
     */
    public static void ecrire(Path fichier, String[] entete, List<String[]> lignes) throws IOException {
        Path dossier = fichier.toAbsolutePath().getParent();
        if (dossier != null) {
            Files.createDirectories(dossier);
        }
        Path tmp = fichier.resolveSibling(fichier.getFileName() + ".tmp");

        try (BufferedWriter bw = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            bw.write(join(entete));
            bw.newLine();
            for (String[] ligne : lignes) {
                bw.write(join(ligne));
                bw.newLine();
            }
        } catch (IOException e) {
            Files.deleteIfExists(tmp);
            throw e;
        }
        Files.move(tmp, fichier, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Découpe une ligne en colonnes (utilisée par AdherentDAO). */
    public static List<String> parseLine(String ligne) {
        List<String> colonnes = new ArrayList<>();
        for (String c : decouper(ligne)) {
            colonnes.add(c);
        }
        return colonnes;
    }

    /** Colle les valeurs avec des ; (utilisée par AdherentDAO). */
    public static String join(String... valeurs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valeurs.length; i++) {
            if (i > 0) {
                sb.append(SEPARATEUR);
            }
            sb.append(proteger(valeurs[i]));
        }
        return sb.toString();
    }

    /**
     * Lit toutes les lignes non vides, en-tête compris, en gardant leur numéro.
     * Sert à l'import pour dire à l'utilisateur quelle ligne est fausse.
     */
    public static List<LigneCsv> lireAvecNumeros(Path fichier) throws IOException {
        List<LigneCsv> lignes = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
            String ligne;
            int numero = 0;
            while ((ligne = br.readLine()) != null) {
                numero++;
                int debut = numero;
                // un champ entre guillemets peut continuer sur la ligne suivante
                while (guillemetOuvert(ligne)) {
                    String suite = br.readLine();
                    if (suite == null) {
                        throw new IOException("Guillemet non fermé à la ligne " + debut);
                    }
                    numero++;
                    ligne = ligne + "\n" + suite;
                }
                if (!ligne.isBlank()) {
                    lignes.add(new LigneCsv(debut, decouper(ligne)));
                }
            }
        }
        return lignes;
    }

    /** Une ligne du fichier avec son numéro (1 = en-tête). */
    public static class LigneCsv {
        private final int numero;
        private final String[] colonnes;

        public LigneCsv(int numero, String[] colonnes) {
            this.numero = numero;
            this.colonnes = colonnes;
        }

        public int getNumero() {
            return numero;
        }

        public String[] getColonnes() {
            return colonnes;
        }
    }

    // Découpe une ligne. Un champ entre guillemets peut contenir des ;
    // et "" veut dire un guillemet dans le texte.
    private static String[] decouper(String ligne) {
        if (!ligne.isEmpty() && ligne.charAt(0) == '﻿') {
            ligne = ligne.substring(1); // BOM ajouté par Excel
        }
        List<String> colonnes = new ArrayList<>();
        StringBuilder champ = new StringBuilder();
        boolean entreGuillemets = false;

        for (int i = 0; i < ligne.length(); i++) {
            char c = ligne.charAt(i);
            if (entreGuillemets) {
                if (c == '"' && i + 1 < ligne.length() && ligne.charAt(i + 1) == '"') {
                    champ.append('"');
                    i++;
                } else if (c == '"') {
                    entreGuillemets = false;
                } else {
                    champ.append(c);
                }
            } else if (c == '"' && champ.length() == 0) {
                entreGuillemets = true;
            } else if (c == SEPARATEUR) {
                colonnes.add(champ.toString());
                champ.setLength(0);
            } else {
                champ.append(c);
            }
        }
        colonnes.add(champ.toString());
        return colonnes.toArray(new String[0]);
    }

    // Met la valeur entre guillemets si elle contient ; " ou un retour à la ligne.
    private static String proteger(String valeur) {
        if (valeur == null) {
            return "";
        }
        if (valeur.contains(";") || valeur.contains("\"") || valeur.contains("\n") || valeur.contains("\r")) {
            return "\"" + valeur.replace("\"", "\"\"") + "\"";
        }
        return valeur;
    }

    // Vrai si la ligne se termine au milieu d'un champ entre guillemets.
    private static boolean guillemetOuvert(String ligne) {
        boolean ouvert = false;
        boolean debutChamp = true;
        for (int i = 0; i < ligne.length(); i++) {
            char c = ligne.charAt(i);
            if (ouvert) {
                if (c == '"' && i + 1 < ligne.length() && ligne.charAt(i + 1) == '"') {
                    i++;
                } else if (c == '"') {
                    ouvert = false;
                }
            } else if (c == '"' && debutChamp) {
                ouvert = true;
            }
            debutChamp = !ouvert && c == SEPARATEUR;
        }
        return ouvert;
    }
}
