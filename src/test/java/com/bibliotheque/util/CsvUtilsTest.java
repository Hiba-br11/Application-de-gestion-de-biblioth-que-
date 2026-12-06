package com.bibliotheque.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvUtilsTest {

    private static final String[] ENTETE = {"isbn", "titre", "auteur", "categorie", "annee",
            "exemplairesTotal", "exemplairesDisponibles"};

    @TempDir
    Path dossier;

    @Test
    void ecrirepuisLire() throws IOException {
        Path f = dossier.resolve("livres.csv");
        List<String[]> lignes = new ArrayList<>();
        lignes.add(new String[]{"9782070368228", "Le Petit Prince", "Antoine de Saint-Exupéry", "Roman", "1943", "3", "2"});
        lignes.add(new String[]{"9782253006329", "L'Étranger", "Albert Camus", "Roman", "1942", "1", "1"});

        CsvUtils.ecrire(f, ENTETE, lignes);
        List<String[]> lu = CsvUtils.lire(f);

        assertEquals(2, lu.size());
        assertArrayEquals(lignes.get(0), lu.get(0));
        assertArrayEquals(lignes.get(1), lu.get(1));
    }

    @Test
    void enteteEtLignesVidesIgnorees() throws IOException {
        Path f = dossier.resolve("a.csv");
        Files.writeString(f, "x;y\n1;2\n\n   \n3;4\n", StandardCharsets.UTF_8);
        List<String[]> lu = CsvUtils.lire(f);
        assertEquals(2, lu.size());
        assertArrayEquals(new String[]{"1", "2"}, lu.get(0));
        assertArrayEquals(new String[]{"3", "4"}, lu.get(1));
    }

    @Test
    void fichierAbsent() throws IOException {
        assertTrue(CsvUtils.lire(dossier.resolve("absent.csv")).isEmpty());
    }

    @Test
    void fichierAvecSeulementEntete() throws IOException {
        Path f = dossier.resolve("vide.csv");
        CsvUtils.ecrire(f, ENTETE, new ArrayList<>());
        assertTrue(CsvUtils.lire(f).isEmpty());
        assertEquals(String.join(";", ENTETE), Files.readAllLines(f).get(0));
    }

    @Test
    void colonnesVidesGardees() throws IOException {
        Path f = dossier.resolve("emprunts.csv");
        Files.writeString(f, "id;isbn;dateRetourReelle\n1;978;\n2;;2026-12-02\n", StandardCharsets.UTF_8);
        List<String[]> lu = CsvUtils.lire(f);
        assertArrayEquals(new String[]{"1", "978", ""}, lu.get(0));
        assertArrayEquals(new String[]{"2", "", "2026-12-02"}, lu.get(1));
    }

    @Test
    void pointVirguleEtGuillemetsDansUnChamp() throws IOException {
        Path f = dossier.resolve("b.csv");
        List<String[]> lignes = new ArrayList<>();
        lignes.add(new String[]{"1", "Roman; tome 2", "Il a dit \"bonjour\"", "ligne1\nligne2", null});
        CsvUtils.ecrire(f, new String[]{"a", "b", "c", "d", "e"}, lignes);

        String[] lu = CsvUtils.lire(f).get(0);
        assertEquals("Roman; tome 2", lu[1]);
        assertEquals("Il a dit \"bonjour\"", lu[2]);
        assertEquals("ligne1\nligne2", lu[3]);
        assertEquals("", lu[4]);
    }

    @Test
    void accentsEtBomExcel() throws IOException {
        Path f = dossier.resolve("excel.csv");
        Files.writeString(f, "﻿isbn;titre\n1;Les Misérables\n", StandardCharsets.UTF_8);
        assertEquals("Les Misérables", CsvUtils.lire(f).get(0)[1]);
    }

    @Test
    void pasDeFichierTmpApresEcriture() throws IOException {
        Path f = dossier.resolve("data").resolve("livres.csv");
        CsvUtils.ecrire(f, ENTETE, new ArrayList<>());
        List<String[]> lignes = new ArrayList<>();
        lignes.add(new String[]{"1", "t", "a", "c", "2000", "1", "1"});
        CsvUtils.ecrire(f, ENTETE, lignes);

        assertTrue(Files.exists(f));
        assertFalse(Files.exists(dossier.resolve("data").resolve("livres.csv.tmp")));
        assertEquals(1, CsvUtils.lire(f).size());
    }

    @Test
    void guillemetNonFerme() throws IOException {
        Path f = dossier.resolve("casse.csv");
        Files.writeString(f, "a;b\n1;\"pas fermé\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> CsvUtils.lire(f));
    }

    @Test
    void joinEtParseLine() {
        assertEquals("1;\"Roman; tome 2\";", CsvUtils.join("1", "Roman; tome 2", null));
        assertEquals(List.of("a", "", "c"), CsvUtils.parseLine("a;;c"));
        assertEquals(List.of("a", "", "b;c", "d\"e"), CsvUtils.parseLine(CsvUtils.join("a", "", "b;c", "d\"e")));
    }

    @Test
    void numerosDeLigne() throws IOException {
        Path f = dossier.resolve("import.csv");
        Files.writeString(f, "isbn;titre\n\n1;\"Titre sur\ndeux lignes\"\n2;B\n", StandardCharsets.UTF_8);
        List<CsvUtils.LigneCsv> lignes = CsvUtils.lireAvecNumeros(f);
        assertEquals(3, lignes.size());
        assertEquals(1, lignes.get(0).getNumero());
        assertEquals(3, lignes.get(1).getNumero());
        assertEquals("Titre sur\ndeux lignes", lignes.get(1).getColonnes()[1]);
        assertEquals(5, lignes.get(2).getNumero());
    }
}
