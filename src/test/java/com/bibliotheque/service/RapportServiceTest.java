package com.bibliotheque.service;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.bibliotheque.dao.EmpruntDAO;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Emprunt;
import com.bibliotheque.model.Livre;

class RapportServiceTest {

    static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 5);

    @TempDir
    Path temp;

    RapportService service;

    @BeforeEach
    void init() {
        List<Livre> livres = List.of(
                new Livre("A", "Le Petit Prince", "Saint-Exupéry", "Roman", 1943, 3, 2),
                new Livre("B", "L'Étranger", "Camus", "Roman", 1942, 2, 1));

        List<Emprunt> emprunts = new ArrayList<>(List.of(
                // en retard : prévu le 15/11, non rendu (20 jours de retard)
                new Emprunt(1, "A", "M1", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15), null),
                // en cours, pas en retard
                new Emprunt(2, "B", "M2", LocalDate.of(2026, 11, 28), LocalDate.of(2026, 12, 12), null),
                // déjà rendu
                new Emprunt(3, "A", "M1", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15),
                        LocalDate.of(2026, 10, 10))));

        ILivreService fauxLivres = new ILivreService() {
            public Optional<Livre> trouverParIsbn(String isbn) {
                return livres.stream().filter(l -> l.getIsbn().equals(isbn)).findFirst();
            }
            public List<Livre> listerTous() { return livres; }
            public void changerDisponibilite(String isbn, int delta) { }
        };

        // DAO en mémoire : aucun fichier lu ni écrit
        EmpruntDAO fauxDao = new EmpruntDAO(temp.resolve("emprunts.csv")) {
            @Override
            public List<Emprunt> lireTous() { return emprunts; }
        };

        EmpruntService empruntService = new EmpruntService(fauxDao, fauxLivres, null,
                () -> 14, () -> 3, () -> AUJOURDHUI);

        service = new RapportService(fauxLivres, empruntService, temp.resolve("rapports"), () -> AUJOURDHUI);
    }

    @Test
    void empruntsEnCours_compteLesNonRendus() throws Exception {
        String rapport = service.rapportEmpruntsEnCours();
        assertTrue(rapport.contains("Total : 2 emprunt(s) en cours"));
    }

    @Test
    void retards_afficheLeNombreDeJours() throws Exception {
        String rapport = service.rapportRetards();
        assertTrue(rapport.contains("Total : 1 retard(s)"));
        assertTrue(rapport.contains("M1"));
        assertTrue(rapport.contains("20"));
    }

    @Test
    void inventaire_totalisesLesExemplaires() throws Exception {
        String rapport = service.rapportInventaire();
        assertTrue(rapport.contains("Total : 2 titre(s), 5 exemplaire(s) dont 3 disponible(s)"));
    }

    @Test
    void statistiques_classeLesPlusEmpruntes() throws Exception {
        String rapport = service.rapportStatistiques();
        assertTrue(rapport.contains("Le Petit Prince"));
        assertTrue(rapport.contains("2026-10 : 1"));
        assertTrue(rapport.contains("2026-11 : 2"));
        assertTrue(rapport.contains("Total : 3 emprunt(s)"));
    }

    @Test
    void genererFichier_ecritLeRapportEnUtf8() throws Exception {
        Path fichier = service.genererFichier("retards", "Adhérent en retard");
        assertTrue(Files.exists(fichier));
        assertTrue(fichier.getFileName().toString().startsWith("retards_"));
        assertEquals("Adhérent en retard", Files.readString(fichier));
    }
}