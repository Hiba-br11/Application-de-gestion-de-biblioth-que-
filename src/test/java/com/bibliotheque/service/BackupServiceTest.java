package com.bibliotheque.service;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.bibliotheque.exception.BibliothequeException;

class BackupServiceTest {

    @TempDir
    Path temp;

    Path data;
    Path backups;
    BackupService service;

    @BeforeEach
    void init() throws Exception {
        data = temp.resolve("data");
        backups = temp.resolve("backups");
        Files.createDirectories(data);
        Files.writeString(data.resolve("livres.csv"), "isbn;titre\n123;Le Petit Prince\n");
        Files.writeString(data.resolve("adherents.csv"), "numero;nom\nA1;Ben Ali\n");
        service = new BackupService(data, backups);
    }

    @Test
    void creerSauvegarde_creeUnZip() throws Exception {
        Path zip = service.creerSauvegarde();
        assertTrue(Files.exists(zip));
        assertTrue(zip.getFileName().toString().endsWith(".zip"));
    }

    @Test
    void restaurer_retrouveLesDonneesOriginales() throws Exception {
        String original = Files.readString(data.resolve("livres.csv"));
        Path zip = service.creerSauvegarde();

        Files.writeString(data.resolve("livres.csv"), "DONNEES CORROMPUES");
        Files.delete(data.resolve("adherents.csv"));

        service.restaurer(zip);

        assertEquals(original, Files.readString(data.resolve("livres.csv")));
        assertTrue(Files.exists(data.resolve("adherents.csv")));
    }

    @Test
    void nettoyerAnciennes_gardeLesNDernieres() throws Exception {
        Files.createDirectories(backups);
        Files.createFile(backups.resolve("backup_2026-01-01_10-00-00.zip"));
        Files.createFile(backups.resolve("backup_2026-01-02_10-00-00.zip"));
        Files.createFile(backups.resolve("backup_2026-01-03_10-00-00.zip"));

        service.nettoyerAnciennes(2);

        List<Path> restantes = service.listerSauvegardes();
        assertEquals(2, restantes.size());
        assertEquals("backup_2026-01-03_10-00-00.zip", restantes.get(0).getFileName().toString());
        assertFalse(Files.exists(backups.resolve("backup_2026-01-01_10-00-00.zip")));
    }

    @Test
    void restaurer_fichierInexistant_leveException() {
        assertThrows(BibliothequeException.class,
                () -> service.restaurer(temp.resolve("absent.zip")));
    }
    @Test
    void donneesPresentes_faux_siFichiersManquants() {
        // init() ne crée que livres.csv et adherents.csv : emprunts.csv manque
        assertFalse(service.donneesPresentes());
    }

    @Test
    void donneesPresentes_vrai_siLesTroisFichiersExistent() throws Exception {
        Files.writeString(data.resolve("emprunts.csv"), "id;isbnLivre\n");
        assertTrue(service.donneesPresentes());
    }

    @Test
    void donneesPresentes_faux_siFichierVide() throws Exception {
        Files.writeString(data.resolve("emprunts.csv"), "id;isbnLivre\n");
        Files.writeString(data.resolve("livres.csv"), "");
        assertFalse(service.donneesPresentes());
    }

    @Test
    void derniereSauvegarde_renvoieLaPlusRecente() throws Exception {
        Files.createDirectories(backups);
        Files.createFile(backups.resolve("backup_2026-01-01_10-00-00.zip"));
        Files.createFile(backups.resolve("backup_2026-01-03_10-00-00.zip"));

        assertEquals("backup_2026-01-03_10-00-00.zip",
                service.derniereSauvegarde().get().getFileName().toString());
    }

    @Test
    void derniereSauvegarde_vide_siAucuneSauvegarde() throws Exception {
        assertTrue(service.derniereSauvegarde().isEmpty());
    }
}