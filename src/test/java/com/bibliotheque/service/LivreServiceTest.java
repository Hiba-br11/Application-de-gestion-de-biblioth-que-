package com.bibliotheque.service;

import com.bibliotheque.dao.LivreDAO;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Livre;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LivreServiceTest {

    @TempDir
    Path tempDir;

    private LivreDAO dao;
    private LivreService service;

    @BeforeEach
    void setUp() {
        dao = new LivreDAO(tempDir.resolve("livres.csv"));
        service = new LivreService(dao);
    }

    private Livre livreValide(String isbn, int total, int disponibles) {
        return new Livre(isbn, "Clean Code", "Robert C. Martin", "Informatique", 2008, total, disponibles);
    }

    @Test
    void ajouterEtListerTous() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 3, 3));
        service.ajouter(livreValide("978-2", 2, 1));

        List<Livre> livres = service.listerTous();

        assertEquals(2, livres.size());
        assertEquals("978-1", livres.get(0).getIsbn());
    }

    @Test
    void ajouterRefuseDoublonEtComptesInvalides() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 3, 3));

        assertThrows(BibliothequeException.class, () -> service.ajouter(livreValide("978-1", 2, 2)));
        assertThrows(BibliothequeException.class, () -> service.ajouter(livreValide("978-3", -1, 0)));
        assertThrows(BibliothequeException.class, () -> service.ajouter(livreValide("978-4", 2, 3)));
        assertThrows(BibliothequeException.class, () -> service.ajouter(new Livre("978-5", "", "Auteur", "Cat", 2020, 1, 1)));
    }

    @Test
    void trouverParIsbnPresentEtAbsent() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 1, 1));

        Optional<Livre> trouve = service.trouverParIsbn("978-1");
        Optional<Livre> absent = service.trouverParIsbn("999");
        Optional<Livre> vide = service.trouverParIsbn("  ");

        assertTrue(trouve.isPresent());
        assertEquals("Clean Code", trouve.get().getTitre());
        assertTrue(absent.isEmpty());
        assertTrue(vide.isEmpty());
    }

    @Test
    void modifierMetAJourLeLivre() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 3, 3));

        service.modifier(new Livre("978-1", "Clean Coder", "Robert C. Martin", "Dev", 2011, 4, 2));

        Livre modifie = service.trouverParIsbn("978-1").orElseThrow();
        assertEquals("Clean Coder", modifie.getTitre());
        assertEquals("Dev", modifie.getCategorie());
        assertEquals(4, modifie.getExemplairesTotal());
        assertEquals(2, modifie.getExemplairesDisponibles());
    }

    @Test
    void modifierRefuseLivreInexistant() {
        assertThrows(BibliothequeException.class,
                () -> service.modifier(livreValide("978-404", 1, 1)));
    }

    @Test
    void supprimerLivreNonEmprunte() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 2, 2));

        service.supprimer("978-1");

        assertTrue(service.trouverParIsbn("978-1").isEmpty());
    }

    @Test
    void supprimerRefuseSiEmprunteOuIntrouvable() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 2, 1));

        assertThrows(BibliothequeException.class, () -> service.supprimer("978-1"));
        assertThrows(BibliothequeException.class, () -> service.supprimer("978-404"));
    }

    @Test
    void changerDisponibiliteEmpruntEtRetour() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 2, 2));

        service.changerDisponibilite("978-1", -1);
        assertEquals(1, service.trouverParIsbn("978-1").orElseThrow().getExemplairesDisponibles());

        service.changerDisponibilite("978-1", 1);
        assertEquals(2, service.trouverParIsbn("978-1").orElseThrow().getExemplairesDisponibles());
    }

    @Test
    void changerDisponibiliteRefuseBornesEtLivreAbsent() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 1, 0));

        assertThrows(BibliothequeException.class, () -> service.changerDisponibilite("978-1", -1));
        assertThrows(BibliothequeException.class, () -> service.changerDisponibilite("978-404", -1));

        service.changerDisponibilite("978-1", 1);
        assertThrows(BibliothequeException.class, () -> service.changerDisponibilite("978-1", 1));
    }

    @Test
    void persistanceApresRechargementDao() throws BibliothequeException {
        service.ajouter(livreValide("978-1", 3, 3));
        service.changerDisponibilite("978-1", -1);

        LivreService recharge = new LivreService(new LivreDAO(tempDir.resolve("livres.csv")));
        Livre livre = recharge.trouverParIsbn("978-1").orElseThrow();

        assertEquals(2, livre.getExemplairesDisponibles());
        assertEquals(3, livre.getExemplairesTotal());
    }
}
