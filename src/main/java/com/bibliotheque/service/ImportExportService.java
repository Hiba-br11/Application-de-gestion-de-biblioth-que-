package com.bibliotheque.service;

import com.bibliotheque.dao.AdherentDAO;
import com.bibliotheque.dao.EmpruntDAO;
import com.bibliotheque.dao.ImportExportDAO;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Adherent;
import com.bibliotheque.model.Emprunt;
import com.bibliotheque.model.Livre;
import com.bibliotheque.util.CsvUtils.LigneCsv;
import com.bibliotheque.util.Logger;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Import d'un CSV de livres et export CSV des livres, adhérents ou emprunts.
 */
public class ImportExportService {

    public static final String LIVRES = "Livres";
    public static final String ADHERENTS = "Adhérents";
    public static final String EMPRUNTS = "Emprunts";

    public static final String[] ENTETE_IMPORT = {"isbn", "titre", "auteur", "categorie", "annee", "exemplaires"};
    public static final String[] ENTETE_LIVRES = {"isbn", "titre", "auteur", "categorie", "annee", "exemplairesTotal", "exemplairesDisponibles"};
    public static final String[] ENTETE_ADHERENTS = {"numero", "nom", "prenom", "email", "telephone", "dateInscription"};
    public static final String[] ENTETE_EMPRUNTS = {"id", "isbnLivre", "numeroAdherent", "dateEmprunt", "dateRetourPrevue", "dateRetourReelle"};

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private final LivreService livreService;
    private final IAdherentService adherentService;
    private final EmpruntService empruntService;
    private final ImportExportDAO dao;

    public ImportExportService() throws BibliothequeException {
        this.livreService = new LivreService();
        this.adherentService = new AdherentService(new AdherentDAO());
        this.empruntService = new EmpruntService(new EmpruntDAO(), livreService, adherentService);
        this.dao = new ImportExportDAO();
    }

    // constructeur pour les tests
    public ImportExportService(LivreService livreService, IAdherentService adherentService,
                               EmpruntService empruntService, ImportExportDAO dao) {
        this.livreService = livreService;
        this.adherentService = adherentService;
        this.empruntService = empruntService;
        this.dao = dao;
    }

    // ---------------------------------------------------------------- IMPORT

    /**
     * Importe les livres d'un fichier CSV.
     * Les lignes fausses sont ignorées et notées dans le rapport.
     * Si simulation = true, on vérifie seulement le fichier sans rien ajouter.
     */
    public RapportImport importerLivres(Path fichier, boolean simulation) throws BibliothequeException {
        List<LigneCsv> lignes = dao.lireCsv(fichier);
        if (lignes.isEmpty()) {
            throw new BibliothequeException("Le fichier est vide.");
        }

        // position de chaque colonne d'après l'en-tête
        String[] entete = lignes.get(0).getColonnes();
        Map<String, Integer> colonnes = new HashMap<>();
        for (int i = 0; i < entete.length; i++) {
            colonnes.put(entete[i].trim().toLowerCase(), i);
        }
        // un fichier exporté par l'application peut aussi être réimporté
        if (!colonnes.containsKey("exemplaires") && colonnes.containsKey("exemplairestotal")) {
            colonnes.put("exemplaires", colonnes.get("exemplairestotal"));
        }
        for (String nom : ENTETE_IMPORT) {
            if (!colonnes.containsKey(nom)) {
                throw new BibliothequeException("En-tête incorrect : la colonne « " + nom + " » manque. "
                        + "En-tête attendu : " + String.join(";", ENTETE_IMPORT));
            }
        }

        // ISBN déjà présents dans le catalogue
        List<String> isbnCatalogue = new ArrayList<>();
        for (Livre l : livreService.listerTous()) {
            isbnCatalogue.add(normaliser(l.getIsbn()));
        }
        // ISBN déjà vus dans ce fichier (ISBN -> numéro de ligne)
        Map<String, Integer> isbnFichier = new HashMap<>();

        RapportImport rapport = new RapportImport(fichier.getFileName().toString(), simulation);

        for (int i = 1; i < lignes.size(); i++) {
            int numero = lignes.get(i).getNumero();
            rapport.ajouterLigneLue();
            try {
                Livre livre = lireLivre(lignes.get(i).getColonnes(), colonnes, entete.length);
                String isbn = normaliser(livre.getIsbn());

                if (isbnFichier.containsKey(isbn)) {
                    throw new BibliothequeException("ISBN " + livre.getIsbn() + " en double (déjà présent ligne "
                            + isbnFichier.get(isbn) + ").");
                }
                isbnFichier.put(isbn, numero);

                if (isbnCatalogue.contains(isbn)) {
                    throw new BibliothequeException("ISBN " + livre.getIsbn() + " existe déjà dans le catalogue.");
                }
                if (!simulation) {
                    livreService.ajouter(livre);
                }
                rapport.ajouterImporte(livre);
            } catch (BibliothequeException e) {
                rapport.ajouterErreur(numero, e.getMessage());
            }
        }

        Logger.info("Import " + fichier.getFileName() + " : " + rapport.resume());
        for (RapportImport.Erreur e : rapport.getErreurs()) {
            Logger.info("Import " + fichier.getFileName() + " - " + e);
        }
        return rapport;
    }

    // Transforme une ligne du CSV en Livre, ou lance une exception avec la raison.
    private Livre lireLivre(String[] c, Map<String, Integer> col, int nbColonnes) throws BibliothequeException {
        if (c.length != nbColonnes) {
            throw new BibliothequeException(c.length + " colonne(s) au lieu de " + nbColonnes + ".");
        }
        String isbn = c[col.get("isbn")].trim();
        String titre = c[col.get("titre")].trim();
        String auteur = c[col.get("auteur")].trim();
        String categorie = c[col.get("categorie")].trim();

        if (isbn.isEmpty()) {
            throw new BibliothequeException("ISBN vide.");
        }
        if (isbn.contains(" ") || isbn.length() > 20) {
            throw new BibliothequeException("ISBN invalide « " + isbn + " ».");
        }
        if (titre.isEmpty()) {
            throw new BibliothequeException("Titre vide.");
        }
        if (auteur.isEmpty()) {
            throw new BibliothequeException("Auteur vide.");
        }
        if (categorie.isEmpty()) {
            throw new BibliothequeException("Catégorie vide.");
        }

        int annee = lireEntier(c[col.get("annee")], "année");
        int anneeMax = LocalDate.now().getYear() + 1;
        if (annee < 0 || annee > anneeMax) {
            throw new BibliothequeException("Année " + annee + " hors limites (0 à " + anneeMax + ").");
        }

        int total = lireEntier(c[col.get("exemplaires")], "exemplaires");
        if (total < 1) {
            throw new BibliothequeException("Nombre d'exemplaires " + total + " : au moins 1 attendu.");
        }

        // un livre importé n'est pas encore emprunté : disponibles = total
        int disponibles = total;
        Integer colDispo = col.get("exemplairesdisponibles");
        if (colDispo != null && !c[colDispo].isBlank()) {
            disponibles = lireEntier(c[colDispo], "exemplaires disponibles");
            if (disponibles < 0 || disponibles > total) {
                throw new BibliothequeException("Exemplaires disponibles " + disponibles
                        + " : doit être entre 0 et " + total + ".");
            }
        }
        return new Livre(isbn, titre, auteur, categorie, annee, total, disponibles);
    }

    private int lireEntier(String valeur, String nomColonne) throws BibliothequeException {
        try {
            return Integer.parseInt(valeur.trim());
        } catch (NumberFormatException e) {
            throw new BibliothequeException("Valeur « " + valeur.trim() + " » invalide pour "
                    + nomColonne + " (nombre entier attendu).");
        }
    }

    // On compare les ISBN sans tirets et en majuscules.
    private String normaliser(String isbn) {
        if (isbn == null) {
            return "";
        }
        return isbn.trim().replace("-", "").toUpperCase();
    }

    /** Écrit la liste des lignes refusées dans un fichier texte. */
    public void ecrireRapportErreurs(RapportImport rapport, Path fichier) throws BibliothequeException {
        List<String> texte = new ArrayList<>();
        texte.add("Rapport d'import : " + rapport.getNomFichier());
        texte.add("Date : " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        texte.add(rapport.resume());
        texte.add("");
        if (rapport.aDesErreurs()) {
            texte.add("Lignes refusées :");
            for (RapportImport.Erreur e : rapport.getErreurs()) {
                texte.add("  - " + e);
            }
        } else {
            texte.add("Aucune erreur.");
        }
        dao.ecrireTexte(fichier, texte);
        Logger.info("Rapport d'erreurs écrit : " + fichier);
    }

    /** Écrit un fichier modèle (en-tête + un exemple) à remplir avant l'import. */
    public void ecrireModele(Path fichier) throws BibliothequeException {
        List<String[]> exemple = new ArrayList<>();
        exemple.add(new String[]{"9782070368228", "Le Petit Prince", "Antoine de Saint-Exupéry", "Roman", "1943", "3"});
        dao.ecrireCsv(fichier, ENTETE_IMPORT, exemple);
    }

    public Path cheminRapportErreurs() {
        return Paths.get("imports", "erreurs_import_" + LocalDateTime.now().format(FORMAT_DATE) + ".txt");
    }

    // ---------------------------------------------------------------- EXPORT

    /**
     * Renvoie les lignes à exporter pour un type (Livres, Adhérents ou Emprunts).
     * Si un filtre est donné, on garde seulement les lignes qui le contiennent.
     */
    public List<String[]> lignesAExporter(String type, String filtre) throws BibliothequeException {
        List<String[]> lignes = new ArrayList<>();

        if (type.equals(LIVRES)) {
            for (Livre l : livreService.listerTous()) {
                lignes.add(new String[]{l.getIsbn(), l.getTitre(), l.getAuteur(), l.getCategorie(),
                        "" + l.getAnnee(), "" + l.getExemplairesTotal(), "" + l.getExemplairesDisponibles()});
            }
        } else if (type.equals(ADHERENTS)) {
            for (Adherent a : adherentService.listerTous()) {
                String date = a.getDateInscription() == null ? "" : a.getDateInscription().toString();
                lignes.add(new String[]{a.getNumero(), a.getNom(), a.getPrenom(), a.getEmail(),
                        a.getTelephone(), date});
            }
        } else if (type.equals(EMPRUNTS)) {
            for (Emprunt e : empruntService.listerTous()) {
                String retour = e.getDateRetourReelle() == null ? "" : e.getDateRetourReelle().toString();
                lignes.add(new String[]{"" + e.getId(), e.getIsbnLivre(), e.getNumeroAdherent(),
                        "" + e.getDateEmprunt(), "" + e.getDateRetourPrevue(), retour});
            }
        } else {
            throw new BibliothequeException("Type d'export inconnu : " + type);
        }

        if (filtre == null || filtre.isBlank()) {
            return lignes;
        }
        String mot = filtre.trim().toLowerCase();
        List<String[]> filtrees = new ArrayList<>();
        for (String[] ligne : lignes) {
            if (String.join(" ", ligne).toLowerCase().contains(mot)) {
                filtrees.add(ligne);
            }
        }
        return filtrees;
    }

    /** Exporte dans un fichier CSV et renvoie le nombre d'éléments exportés. */
    public int exporter(String type, String filtre, Path fichier) throws BibliothequeException {
        List<String[]> lignes = lignesAExporter(type, filtre);
        dao.ecrireCsv(fichier, getEntete(type), lignes);
        Logger.info("Export " + type + " : " + lignes.size() + " élément(s) dans " + fichier);
        return lignes.size();
    }

    /** Exporte une liste de livres déjà filtrée (par exemple depuis l'écran Livres). */
    public int exporterLivres(List<Livre> livres, Path fichier) throws BibliothequeException {
        List<String[]> lignes = new ArrayList<>();
        for (Livre l : livres) {
            lignes.add(new String[]{l.getIsbn(), l.getTitre(), l.getAuteur(), l.getCategorie(),
                    "" + l.getAnnee(), "" + l.getExemplairesTotal(), "" + l.getExemplairesDisponibles()});
        }
        dao.ecrireCsv(fichier, ENTETE_LIVRES, lignes);
        Logger.info("Export de " + lignes.size() + " livre(s) dans " + fichier);
        return lignes.size();
    }

    public String[] getEntete(String type) {
        if (type.equals(ADHERENTS)) {
            return ENTETE_ADHERENTS;
        }
        if (type.equals(EMPRUNTS)) {
            return ENTETE_EMPRUNTS;
        }
        return ENTETE_LIVRES;
    }

    public Path cheminExport(String type) {
        String nom = type.equals(ADHERENTS) ? "adherents" : type.toLowerCase();
        return Paths.get("exports", nom + "_" + LocalDateTime.now().format(FORMAT_DATE) + ".csv");
    }
}
