package com.bibliotheque.service;

import com.bibliotheque.dao.EmpruntDAO;
import com.bibliotheque.exception.AdherentEnRetardException;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.exception.LimiteEmpruntsException;
import com.bibliotheque.exception.LivreIndisponibleException;
import com.bibliotheque.model.Adherent;
import com.bibliotheque.model.Emprunt;
import com.bibliotheque.model.Livre;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class EmpruntServiceTest {

    @TempDir Path dossier;

    private FakeLivreService livres;
    private FakeAdherentService adherents;
    private EmpruntService service;
    private final LocalDate[] jour = {LocalDate.of(2026, 12, 2)};

    @BeforeEach
    void init() {
        livres = new FakeLivreService();
        livres.ajouter("L1", 1);
        livres.ajouter("L2", 3);
        livres.ajouter("L3", 3);
        adherents = new FakeAdherentService("A1", "A2");
        service = new EmpruntService(new EmpruntDAO(dossier.resolve("emprunts.csv")),
            livres, adherents, () -> 14, () -> 2, () -> jour[0]);
    }

    @Test
    void emprunt_ok_calcule_date_prevue_et_decremente() throws BibliothequeException {
        Emprunt e = service.enregistrerEmprunt("L2", "A1");
        assertEquals(1, e.getId());
        assertEquals(LocalDate.of(2026, 12, 16), e.getDateRetourPrevue());
        assertEquals(2, livres.dispo.get("L2"));
        assertEquals(1, service.listerEnCours().size());
    }

    @Test
    void id_auto_incremente() throws BibliothequeException {
        service.enregistrerEmprunt("L2", "A1");
        assertEquals(2, service.enregistrerEmprunt("L3", "A2").getId());
    }

    @Test
    void livre_indisponible_refuse() throws BibliothequeException {
        service.enregistrerEmprunt("L1", "A1");
        assertThrows(LivreIndisponibleException.class, () -> service.enregistrerEmprunt("L1", "A2"));
    }

    @Test
    void limite_emprunts_atteinte() throws BibliothequeException {
        service.enregistrerEmprunt("L2", "A1");
        service.enregistrerEmprunt("L3", "A1");
        assertThrows(LimiteEmpruntsException.class, () -> service.enregistrerEmprunt("L1", "A1"));
    }

    @Test
    void adherent_en_retard_ne_peut_pas_emprunter() throws BibliothequeException {
        service.enregistrerEmprunt("L2", "A1");
        jour[0] = jour[0].plusDays(20);
        assertEquals(1, service.listerEnRetard().size());
        assertThrows(AdherentEnRetardException.class, () -> service.enregistrerEmprunt("L3", "A1"));
    }

    @Test
    void retour_remet_exemplaire_disponible_et_refuse_double_retour() throws BibliothequeException {
        Emprunt e = service.enregistrerEmprunt("L1", "A1");
        service.enregistrerRetour(e.getId());
        assertEquals(1, livres.dispo.get("L1"));
        assertTrue(service.listerEnCours().isEmpty());
        assertThrows(BibliothequeException.class, () -> service.enregistrerRetour(e.getId()));
    }

    @Test
    void retour_emprunt_inconnu() {
        assertThrows(BibliothequeException.class, () -> service.enregistrerRetour(99));
    }

    @Test
    void historique_filtre() throws BibliothequeException {
        service.enregistrerEmprunt("L2", "A1");
        jour[0] = jour[0].plusDays(5);
        service.enregistrerEmprunt("L3", "A2");
        assertEquals(2, service.historique(null, null, null, null).size());
        assertEquals(1, service.historique("A2", null, null, null).size());
        assertEquals(1, service.historique(null, "L2", null, null).size());
        assertEquals(1, service.historique(null, null, LocalDate.of(2026, 12, 5), null).size());
    }

    // ---- Fausses implémentations ----

    static class FakeLivreService implements ILivreService {
        final Map<String, Integer> dispo = new HashMap<>();
        static final int TOTAL = 5;

        void ajouter(String isbn, int d) { dispo.put(isbn, d); }

        private Livre construire(String isbn) {
            return new Livre(isbn, "Titre " + isbn, "Auteur", "Roman", 2000, TOTAL, dispo.get(isbn));
        }

        @Override public Optional<Livre> trouverParIsbn(String isbn) {
            return dispo.containsKey(isbn) ? Optional.of(construire(isbn)) : Optional.empty();
        }

        @Override public List<Livre> listerTous() {
            List<Livre> l = new ArrayList<>();
            dispo.keySet().forEach(i -> l.add(construire(i)));
            return l;
        }

        @Override public void changerDisponibilite(String isbn, int delta) throws BibliothequeException {
            int n = dispo.get(isbn) + delta;
            if (n < 0 || n > TOTAL) throw new BibliothequeException("Disponibilité invalide");
            dispo.put(isbn, n);
        }
    }

    static class FakeAdherentService implements IAdherentService {
        private final List<String> numeros;

        FakeAdherentService(String... numeros) { this.numeros = List.of(numeros); }

        private Adherent construire(String n) {
            return new Adherent(n, "Nom" + n, "Prenom" + n, n + "@mail.tn", "20000000", LocalDate.of(2026, 1, 1));
        }

        @Override public Optional<Adherent> trouverParNumero(String numero) {
            return numeros.contains(numero) ? Optional.of(construire(numero)) : Optional.empty();
        }

        @Override public List<Adherent> listerTous() {
            List<Adherent> l = new ArrayList<>();
            numeros.forEach(n -> l.add(construire(n)));
            return l;
        }
    }
}
