package com.bibliotheque.service;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Emprunt;
import com.bibliotheque.util.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import com.bibliotheque.model.Livre;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Génération des rapports. Utilise uniquement les services des autres, jamais les fichiers de données. */
public class RapportService {

    private final ILivreService livreService;
    private final EmpruntService empruntService;
    private final Path dossierRapports;
    private final Supplier<LocalDate> horloge;

    public RapportService(ILivreService livreService, EmpruntService empruntService) {
        this(livreService, empruntService, Paths.get("rapports"), LocalDate::now);
    }

    /** Constructeur pour les tests (dossier temporaire, date du jour injectable). */
    public RapportService(ILivreService livreService, EmpruntService empruntService,
                          Path dossierRapports, Supplier<LocalDate> horloge) {
        this.livreService = livreService;
        this.empruntService = empruntService;
        this.dossierRapports = dossierRapports;
        this.horloge = horloge;
    }

    /** F-R2 : emprunts actifs avec leurs dates prévues. */
    public String rapportEmpruntsEnCours() throws BibliothequeException {
        List<Emprunt> liste = empruntService.listerEnCours();
        StringBuilder sb = new StringBuilder();
        sb.append("RAPPORT : EMPRUNTS EN COURS\n");
        sb.append("Date : ").append(horloge.get()).append("\n\n");
        sb.append(String.format("%-5s %-15s %-12s %-12s%n", "ID", "ISBN", "Adhérent", "Retour prévu"));
        for (Emprunt e : liste) {
            sb.append(String.format("%-5d %-15s %-12s %-12s%n",
                    e.getId(), e.getIsbnLivre(), e.getNumeroAdherent(), e.getDateRetourPrevue()));
        }
        sb.append("\nTotal : ").append(liste.size()).append(" emprunt(s) en cours\n");
        return sb.toString();
    }

    /** F-R3 : adhérents et livres en retard, avec le nombre de jours de retard. */
    public String rapportRetards() throws BibliothequeException {
        LocalDate aujourdhui = horloge.get();
        List<Emprunt> liste = empruntService.listerEnRetard();
        StringBuilder sb = new StringBuilder();
        sb.append("RAPPORT : RETARDS\n");
        sb.append("Date : ").append(aujourdhui).append("\n\n");
        sb.append(String.format("%-5s %-15s %-12s %-12s %s%n",
                "ID", "ISBN", "Adhérent", "Retour prévu", "Jours de retard"));
        for (Emprunt e : liste) {
            long jours = ChronoUnit.DAYS.between(e.getDateRetourPrevue(), aujourdhui);
            sb.append(String.format("%-5d %-15s %-12s %-12s %d%n",
                    e.getId(), e.getIsbnLivre(), e.getNumeroAdherent(), e.getDateRetourPrevue(), jours));
        }
        sb.append("\nTotal : ").append(liste.size()).append(" retard(s)\n");
        return sb.toString();
    }

    /** Écrit le rapport dans rapports/<nom>_yyyy-MM-dd_HH-mm-ss.txt (UTF-8) et renvoie le chemin. */
    public Path genererFichier(String nomRapport, String contenu) throws BibliothequeException {
        String horodatage = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        Path fichier = dossierRapports.resolve(nomRapport + "_" + horodatage + ".txt");
        try {
            Files.createDirectories(dossierRapports);
            Files.writeString(fichier, contenu, StandardCharsets.UTF_8);
            Logger.info("Rapport généré : " + fichier.getFileName());
            return fichier;
        } catch (IOException e) {
            Logger.erreur("Génération du rapport impossible", e);
            throw new BibliothequeException("Impossible de générer le rapport", e);
        }
    }
    /** F-R1 : liste complète des livres avec quantités totales et disponibles. */
    public String rapportInventaire() throws BibliothequeException {
        List<Livre> livres = livreService.listerTous();
        StringBuilder sb = new StringBuilder();
        sb.append("RAPPORT : INVENTAIRE\n");
        sb.append("Date : ").append(horloge.get()).append("\n\n");
        sb.append(String.format("%-15s %-30s %-6s %s%n", "ISBN", "Titre", "Total", "Disponibles"));
        int total = 0;
        int dispo = 0;
        for (Livre l : livres) {
            sb.append(String.format("%-15s %-30s %-6d %d%n", l.getIsbn(), l.getTitre(),
                    l.getExemplairesTotal(), l.getExemplairesDisponibles()));
            total += l.getExemplairesTotal();
            dispo += l.getExemplairesDisponibles();
        }
        sb.append("\nTotal : ").append(livres.size()).append(" titre(s), ")
          .append(total).append(" exemplaire(s) dont ").append(dispo).append(" disponible(s)\n");
        return sb.toString();
    }

    /** F-R4 : livres les plus empruntés, adhérents les plus actifs, emprunts par mois. */
    public String rapportStatistiques() throws BibliothequeException {
        List<Emprunt> emprunts = empruntService.listerTous();

        Map<String, String> titres = new HashMap<>();
        for (Livre l : livreService.listerTous()) {
            titres.put(l.getIsbn(), l.getTitre());
        }

        Map<String, Long> parLivre = emprunts.stream()
                .collect(Collectors.groupingBy(Emprunt::getIsbnLivre, Collectors.counting()));
        Map<String, Long> parAdherent = emprunts.stream()
                .collect(Collectors.groupingBy(Emprunt::getNumeroAdherent, Collectors.counting()));
        Map<YearMonth, Long> parMois = emprunts.stream()
                .collect(Collectors.groupingBy(e -> YearMonth.from(e.getDateEmprunt()),
                        TreeMap::new, Collectors.counting()));

        StringBuilder sb = new StringBuilder();
        sb.append("RAPPORT : STATISTIQUES\n");
        sb.append("Date : ").append(horloge.get()).append("\n\n");
        sb.append("Livres les plus empruntés :\n");
        ajouterTop(sb, parLivre, titres);
        sb.append("\nAdhérents les plus actifs :\n");
        ajouterTop(sb, parAdherent, Collections.emptyMap());
        sb.append("\nEmprunts par mois :\n");
        for (Map.Entry<YearMonth, Long> en : parMois.entrySet()) {
            sb.append(String.format("  %s : %d%n", en.getKey(), en.getValue()));
        }
        sb.append("\nTotal : ").append(emprunts.size()).append(" emprunt(s)\n");
        return sb.toString();
    }

    private void ajouterTop(StringBuilder sb, Map<String, Long> compteurs, Map<String, String> libelles) {
        compteurs.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .forEach(en -> sb.append(String.format("  %-40s %d emprunt(s)%n",
                        libelles.getOrDefault(en.getKey(), en.getKey()), en.getValue())));
    }
}