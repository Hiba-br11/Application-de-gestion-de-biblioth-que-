package com.bibliotheque.controller;

import com.bibliotheque.dao.EmpruntDAO;
import com.bibliotheque.dao.AdherentDAO;
import com.bibliotheque.exception.AdherentException;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.service.AdherentService;
import com.bibliotheque.service.EmpruntService;
import com.bibliotheque.service.IAdherentService;
import com.bibliotheque.service.ILivreService;
import com.bibliotheque.service.LivreService;
import com.bibliotheque.service.RapportService;

import java.nio.file.Path;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;

/** Contrôleur de l'écran des rapports (rapports.fxml) : aperçu et génération de fichiers. */
public class RapportsController {

    private static final String[] NOMS = {
        "Inventaire", "Emprunts en cours", "Retards", "Statistiques"
    };
    private static final String[] FICHIERS = {
        "inventaire", "emprunts-en-cours", "retards", "statistiques"
    };

    @FXML private ComboBox<String> choixRapport;
    @FXML private TextArea apercu;

    private final RapportService service;

    public RapportsController() {
        ILivreService livres = new LivreService();
        IAdherentService adherents;
        try {
            adherents = new AdherentService(new AdherentDAO());
        } catch (AdherentException e) {
            throw new RuntimeException(e);
        }
        EmpruntService emprunts = new EmpruntService(new EmpruntDAO(), livres, adherents);
        this.service = new RapportService(livres, emprunts);
    }

    @FXML
    private void initialize() {
        choixRapport.getItems().addAll(NOMS);
        choixRapport.getSelectionModel().selectFirst();
    }

    @FXML
    private void afficher() {
        try {
            apercu.setText(construire());
        } catch (BibliothequeException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void genererFichier() {
        try {
            String contenu = construire();
            apercu.setText(contenu);
            int i = choixRapport.getSelectionModel().getSelectedIndex();
            Path fichier = service.genererFichier(FICHIERS[i], contenu);
            new Alert(Alert.AlertType.INFORMATION,
                    "Rapport généré : " + fichier).showAndWait();
        } catch (BibliothequeException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    private String construire() throws BibliothequeException {
        return switch (choixRapport.getSelectionModel().getSelectedIndex()) {
            case 0 -> service.rapportInventaire();
            case 1 -> service.rapportEmpruntsEnCours();
            case 2 -> service.rapportRetards();
            default -> service.rapportStatistiques();
        };
    }
}