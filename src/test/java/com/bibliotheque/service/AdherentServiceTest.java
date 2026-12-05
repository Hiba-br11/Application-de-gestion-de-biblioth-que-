package com.bibliotheque.service;

import com.bibliotheque.dao.AdherentDAO;
import com.bibliotheque.exception.AdherentException;
import com.bibliotheque.model.Adherent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AdherentServiceTest {

    @TempDir
    Path tempDir;

    private AdherentDAO dao;
    private AdherentService service;

    @BeforeEach
    void setUp() throws AdherentException {
        dao = new AdherentDAO(tempDir.resolve("adherents.csv"));
        service = new AdherentService(dao);
    }

    private Adherent creerValide(String numero) {
        return new Adherent(numero, "Chaabene", "Meriem", "meriem@mail.com", "22334455", LocalDate.now());
    }

    @Test
    void ajouterEtTrouverParNumero() throws AdherentException {
        service.ajouter(creerValide("ADH001"));

        assertTrue(service.trouverParNumero("ADH001").isPresent());
        assertEquals(1, service.listerTous().size());
    }

    @Test
    void ajouterDoublonRefuse() throws AdherentException {
        service.ajouter(creerValide("ADH001"));

        assertThrows(AdherentException.class, () -> service.ajouter(creerValide("ADH001")));
    }

    @Test
    void validationEmailEtTelephone() {
        Adherent emailInvalide = new Adherent("ADH002", "Nom", "Prenom", "email-invalide", "22334455", LocalDate.now());
        Adherent telInvalide = new Adherent("ADH003", "Nom", "Prenom", "a@b.com", "123", LocalDate.now());

        assertThrows(AdherentException.class, () -> service.ajouter(emailInvalide));
        assertThrows(AdherentException.class, () -> service.ajouter(telInvalide));
    }

    @Test
    void modifierAdherent() throws AdherentException {
        service.ajouter(creerValide("ADH001"));
        Adherent modifie = new Adherent("ADH001", "Ben Ali", "Meriem", "new@mail.com", "99887766", LocalDate.now());

        service.modifier(modifie);

        assertEquals("Ben Ali", service.trouverParNumero("ADH001").orElseThrow().getNom());
    }

    @Test
    void supprimerSansEmpruntReussit() throws AdherentException {
        service.ajouter(creerValide("ADH001"));

        service.supprimer("ADH001");

        assertTrue(service.trouverParNumero("ADH001").isEmpty());
    }

    @Test
    void supprimerAvecEmpruntEnCoursRefuse() throws AdherentException {
        EmpruntVerifier avecEmprunt = new EmpruntVerifier() {
            @Override public boolean aDesEmpruntsEnCours(String n) { return true; }
            @Override public boolean aUnRetard(String n) { return false; }
            @Override public int nombreEmpruntsEnCours(String n) { return 1; }
        };
        AdherentService serviceBloque = new AdherentService(dao, avecEmprunt, 3);
        serviceBloque.ajouter(creerValide("ADH001"));

        assertThrows(AdherentException.class, () -> serviceBloque.supprimer("ADH001"));
    }

    @Test
    void verifierDroitEmpruntRefuseSiRetardOuLimiteAtteinte() throws AdherentException {
        EmpruntVerifier verifierRetard = new EmpruntVerifier() {
            @Override public boolean aDesEmpruntsEnCours(String n) { return true; }
            @Override public boolean aUnRetard(String n) { return true; }
            @Override public int nombreEmpruntsEnCours(String n) { return 1; }
        };
        AdherentService s1 = new AdherentService(dao, verifierRetard, 3);
        s1.ajouter(creerValide("ADH001"));
        assertThrows(AdherentException.class, () -> s1.verifierDroitEmprunt("ADH001"));

        EmpruntVerifier verifierMax = new EmpruntVerifier() {
            @Override public boolean aDesEmpruntsEnCours(String n) { return true; }
            @Override public boolean aUnRetard(String n) { return false; }
            @Override public int nombreEmpruntsEnCours(String n) { return 3; }
        };
        AdherentService s2 = new AdherentService(dao, verifierMax, 3);
        assertThrows(AdherentException.class, () -> s2.verifierDroitEmprunt("ADH001"));
    }
}