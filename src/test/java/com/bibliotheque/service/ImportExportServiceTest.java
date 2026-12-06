package com.bibliotheque.service;

import com.bibliotheque.dao.AdherentDAO;
import com.bibliotheque.dao.EmpruntDAO;
import com.bibliotheque.dao.ImportExportDAO;
import com.bibliotheque.dao.LivreDAO;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Adherent;
import com.bibliotheque.model.Livre;
import com.bibliotheque.util.CsvUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Tous les fichiers sont dans un dossier temporaire : data/ n'est pas touché.
class ImportExportServiceTest {

    private static final String ENTETE = "isbn;titre;auteur;categorie;annee;exemplaires\n";

    @TempDir
    Path temp;

    LivreService livres;
    AdherentService adherents;
    ImportExportService service;

    @BeforeEach
    void init() throws Exception {
        livres = new LivreService(new LivreDAO(temp.resolve("livres.csv")));
        adherents = new AdherentService(new AdherentDAO(temp.resolve("adherents.csv")));
        EmpruntService emprunts = new EmpruntService(new EmpruntDAO(temp.resolve("emprunts.csv")), livres, adherents);
        service = new ImportExportService(livres, adherents, emprunts, new ImportExportDAO());
    }

    private Path csv(String contenu) throws Exception {
        Path f = temp.resolve("import.csv");
        Files.writeString(f, contenu, StandardCharsets.UTF_8);
        return f;
    }

    @Test
    void importValide() throws Exception {
        Path f = csv(ENTETE
                + "9782070368228;Le Petit Prince;Antoine de Saint-Exupéry;Roman;1943;3\n"
                + "9782253006329;L'Étranger;Albert Camus;Roman;1942;2\n");
        RapportImport r = service.importerLivres(f, false);

        assertEquals(2, r.getLignesLues());
        assertEquals(2, r.getImportes().size());
        assertFalse(r.aDesErreurs());

        Livre l = livres.trouverParIsbn("9782070368228").get();
        assertEquals("Antoine de Saint-Exupéry", l.getAuteur());
        assertEquals(3, l.getExemplairesTotal());
        assertEquals(3, l.getExemplairesDisponibles());
    }

    @Test
    void lignesInvalidesAvecNumeroEtMotif() throws Exception {
        Path f = csv(ENTETE
                + "111;Bon livre;Auteur;Roman;2001;1\n"      // ligne 2 : ok
                + "222;Sans année;Auteur;Roman;abc;1\n"      // ligne 3
                + ";Sans ISBN;Auteur;Roman;2001;1\n"         // ligne 4
                + "333;Trop;de;colonnes;2001;1;x\n"          // ligne 5
                + "444;Zéro exemplaire;Auteur;Roman;2001;0\n" // ligne 6
                + "111;Doublon;Auteur;Roman;2001;1\n"        // ligne 7
                + "555;Futur;Auteur;Essai;3000;2\n");        // ligne 8
        RapportImport r = service.importerLivres(f, false);

        assertEquals(7, r.getLignesLues());
        assertEquals(1, r.getImportes().size());
        assertEquals(1, livres.listerTous().size());

        List<RapportImport.Erreur> e = r.getErreurs();
        assertEquals(6, e.size());
        assertEquals(3, e.get(0).getLigne());
        assertTrue(e.get(0).getMotif().contains("année"));
        assertEquals(4, e.get(1).getLigne());
        assertTrue(e.get(1).getMotif().contains("ISBN vide"));
        assertEquals(5, e.get(2).getLigne());
        assertTrue(e.get(2).getMotif().contains("colonne"));
        assertEquals(6, e.get(3).getLigne());
        assertEquals(7, e.get(4).getLigne());
        assertTrue(e.get(4).getMotif().contains("ligne 2"));
        assertEquals(8, e.get(5).getLigne());
        assertTrue(e.get(5).getMotif().contains("hors limites"));
    }

    @Test
    void isbnDejaDansLeCatalogue() throws Exception {
        livres.ajouter(new Livre("111", "Déjà là", "A", "Roman", 2000, 1, 1));
        RapportImport r = service.importerLivres(csv(ENTETE + "111;Autre;B;Roman;2001;2\n"), false);

        assertEquals(0, r.getImportes().size());
        assertTrue(r.getErreurs().get(0).getMotif().contains("existe déjà"));
        assertEquals("Déjà là", livres.trouverParIsbn("111").get().getTitre());
    }

    @Test
    void simulationNAjouteRien() throws Exception {
        RapportImport r = service.importerLivres(csv(ENTETE + "111;T;A;Roman;2001;2\n"), true);
        assertTrue(r.isSimulation());
        assertEquals(1, r.getImportes().size());
        assertTrue(livres.listerTous().isEmpty());
    }

    @Test
    void mauvaisEntete() throws Exception {
        Path f = csv("code;nom\n111;T\n");
        BibliothequeException e = assertThrows(BibliothequeException.class, () -> service.importerLivres(f, false));
        assertTrue(e.getMessage().contains("En-tête incorrect"));
    }

    @Test
    void colonnesDansUnAutreOrdre() throws Exception {
        Path f = csv("Titre;ISBN;Exemplaires;Annee;Categorie;Auteur\n\"Roman; tome 2\";999;4;2010;Roman;X\n");
        RapportImport r = service.importerLivres(f, false);

        assertFalse(r.aDesErreurs());
        Livre l = r.getImportes().get(0);
        assertEquals("999", l.getIsbn());
        assertEquals("Roman; tome 2", l.getTitre());
        assertEquals("X", l.getAuteur());
        assertEquals(4, l.getExemplairesTotal());
        assertTrue(livres.trouverParIsbn("999").isPresent());
    }

    @Test
    void fichierVideOuAbsent() throws Exception {
        assertThrows(BibliothequeException.class, () -> service.importerLivres(csv(""), false));
        assertThrows(BibliothequeException.class, () -> service.importerLivres(temp.resolve("absent.csv"), false));
    }

    @Test
    void exportPuisReimport() throws Exception {
        livres.ajouter(new Livre("111", "Les Misérables", "Victor Hugo", "Roman", 1862, 3, 1));
        livres.ajouter(new Livre("222", "Candide", "Voltaire", "Conte", 1759, 1, 1));
        Path export = temp.resolve("exports").resolve("livres.csv");

        assertEquals(2, service.exporter(ImportExportService.LIVRES, "", export));
        List<String[]> lignes = CsvUtils.lire(export);
        assertEquals(2, lignes.size());
        assertArrayEquals(new String[]{"111", "Les Misérables", "Victor Hugo", "Roman", "1862", "3", "1"}, lignes.get(0));

        // on réimporte dans un autre catalogue vide
        LivreService autre = new LivreService(new LivreDAO(temp.resolve("autre.csv")));
        ImportExportService service2 = new ImportExportService(autre, adherents,
                new EmpruntService(new EmpruntDAO(temp.resolve("e2.csv")), autre, adherents), new ImportExportDAO());
        RapportImport r = service2.importerLivres(export, false);

        assertFalse(r.aDesErreurs());
        assertEquals(1, autre.trouverParIsbn("111").get().getExemplairesDisponibles());
    }

    @Test
    void exportFiltre() throws Exception {
        livres.ajouter(new Livre("111", "Les Misérables", "Victor Hugo", "Roman", 1862, 1, 1));
        livres.ajouter(new Livre("222", "Candide", "Voltaire", "Conte", 1759, 1, 1));
        Path export = temp.resolve("filtre.csv");

        assertEquals(1, service.exporter(ImportExportService.LIVRES, "hugo", export));
        assertEquals("111", CsvUtils.lire(export).get(0)[0]);
    }

    @Test
    void exportAdherentsEtEmprunts() throws Exception {
        adherents.ajouter(new Adherent("A1", "Ben Ali", "Sami", "sami@mail.tn", "22123456", LocalDate.of(2026, 12, 1)));
        Path fa = temp.resolve("adh.csv");
        assertEquals(1, service.exporter(ImportExportService.ADHERENTS, null, fa));
        assertEquals(String.join(";", ImportExportService.ENTETE_ADHERENTS), Files.readAllLines(fa).get(0));
        assertEquals("2026-12-01", CsvUtils.lire(fa).get(0)[5]);

        Path fe = temp.resolve("emp.csv");
        assertEquals(0, service.exporter(ImportExportService.EMPRUNTS, "", fe));
        assertEquals(String.join(";", ImportExportService.ENTETE_EMPRUNTS), Files.readAllLines(fe).get(0));
    }

    @Test
    void rapportErreursEtModele() throws Exception {
        RapportImport r = service.importerLivres(csv(ENTETE + "1;T;A;R;x;1\n"), false);
        Path rapport = temp.resolve("rapports").resolve("err.txt");
        service.ecrireRapportErreurs(r, rapport);
        assertTrue(Files.readString(rapport).contains("Ligne 2"));

        // le modèle doit lui-même être un fichier valide
        Path modele = temp.resolve("modele.csv");
        service.ecrireModele(modele);
        RapportImport rm = service.importerLivres(modele, true);
        assertFalse(rm.aDesErreurs());
        assertEquals(1, rm.getImportes().size());
    }
}
