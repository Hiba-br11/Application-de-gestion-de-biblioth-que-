package com.bibliotheque.controller;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.service.ImportExportService;
import com.bibliotheque.service.RapportImport;
import com.bibliotheque.util.Logger;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Path;

/**
 * Contrôleur de l'écran Import / Export (importexport.fxml).
 */
public class ImportExportController {

    @FXML private Label fichierChoisi;
    @FXML private CheckBox simulation;
    @FXML private Button boutonImporter;
    @FXML private Label resumeImport;
    @FXML private TableView<RapportImport.Erreur> tableErreurs;
    @FXML private TableColumn<RapportImport.Erreur, Integer> colLigne;
    @FXML private TableColumn<RapportImport.Erreur, String> colMotif;
    @FXML private Button boutonRapport;

    @FXML private ComboBox<String> typeExport;
    @FXML private TextField filtreExport;
    @FXML private Label compteExport;

    private ImportExportService service;
    private File fichierImport;
    private RapportImport dernierRapport;

    @FXML
    private void initialize() {
        // PropertyValueFactory utilise getLigne() et getMotif()
        colLigne.setCellValueFactory(new PropertyValueFactory<>("ligne"));
        colMotif.setCellValueFactory(new PropertyValueFactory<>("motif"));
        tableErreurs.setPlaceholder(new Label("Aucune erreur."));

        typeExport.getItems().addAll(ImportExportService.LIVRES, ImportExportService.ADHERENTS,
                ImportExportService.EMPRUNTS);
        typeExport.setValue(ImportExportService.LIVRES);
        typeExport.setOnAction(e -> afficherCompte());
        filtreExport.textProperty().addListener((obs, ancien, nouveau) -> afficherCompte());

        boutonImporter.setDisable(true);
        boutonRapport.setDisable(true);

        try {
            service = new ImportExportService();
            afficherCompte();
        } catch (BibliothequeException e) {
            Logger.erreur("Écran Import / Export", e);
            erreur("Impossible de charger les données : " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- IMPORT

    @FXML
    private void choisirFichier() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Choisir un fichier CSV");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichiers CSV", "*.csv"));
        File f = fc.showOpenDialog(fichierChoisi.getScene().getWindow());
        if (f != null) {
            fichierImport = f;
            fichierChoisi.setText(f.getName());
            boutonImporter.setDisable(service == null);
            viderResultat();
        }
    }

    @FXML
    private void importer() {
        if (service == null || fichierImport == null) {
            return;
        }
        try {
            dernierRapport = service.importerLivres(fichierImport.toPath(), simulation.isSelected());
            resumeImport.setText(dernierRapport.resume());
            tableErreurs.getItems().setAll(dernierRapport.getErreurs());
            boutonRapport.setDisable(!dernierRapport.aDesErreurs());
            afficherCompte();

            if (dernierRapport.aDesErreurs()) {
                new Alert(Alert.AlertType.WARNING, dernierRapport.resume()
                        + "\nLes lignes refusées sont dans le tableau.").showAndWait();
            } else {
                info(dernierRapport.resume());
            }
        } catch (BibliothequeException e) {
            viderResultat();
            erreur(e.getMessage());
        }
    }

    @FXML
    private void enregistrerRapport() {
        if (dernierRapport == null) {
            return;
        }
        File f = choisirDestination("Enregistrer le rapport d'erreurs", service.cheminRapportErreurs(), "*.txt");
        if (f == null) {
            return;
        }
        try {
            service.ecrireRapportErreurs(dernierRapport, f.toPath());
            info("Rapport enregistré :\n" + f.getAbsolutePath());
        } catch (BibliothequeException e) {
            erreur(e.getMessage());
        }
    }

    @FXML
    private void telechargerModele() {
        if (service == null) {
            return;
        }
        File f = choisirDestination("Enregistrer le modèle", Path.of("imports", "modele_import_livres.csv"), "*.csv");
        if (f == null) {
            return;
        }
        try {
            service.ecrireModele(f.toPath());
            info("Modèle enregistré :\n" + f.getAbsolutePath());
        } catch (BibliothequeException e) {
            erreur(e.getMessage());
        }
    }

    // ---------------------------------------------------------------- EXPORT

    @FXML
    private void exporter() {
        if (service == null) {
            return;
        }
        String type = typeExport.getValue();
        File f = choisirDestination("Exporter", service.cheminExport(type), "*.csv");
        if (f == null) {
            return;
        }
        try {
            int n = service.exporter(type, filtreExport.getText(), f.toPath());
            info(n + " élément(s) exporté(s) dans :\n" + f.getAbsolutePath());
        } catch (BibliothequeException e) {
            erreur(e.getMessage());
        }
    }

    private void afficherCompte() {
        if (service == null) {
            return;
        }
        try {
            int n = service.lignesAExporter(typeExport.getValue(), filtreExport.getText()).size();
            compteExport.setText(n + " élément(s) seront exportés.");
        } catch (BibliothequeException e) {
            compteExport.setText("Erreur : " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- outils

    // Ouvre la fenêtre "Enregistrer sous" dans le dossier proposé (créé si besoin).
    private File choisirDestination(String titre, Path propose, String extension) {
        FileChooser fc = new FileChooser();
        fc.setTitle(titre);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(extension, extension));
        fc.setInitialFileName(propose.getFileName().toString());
        File dossier = propose.toAbsolutePath().getParent().toFile();
        if (dossier.exists() || dossier.mkdirs()) {
            fc.setInitialDirectory(dossier);
        }
        return fc.showSaveDialog(fichierChoisi.getScene().getWindow());
    }

    private void viderResultat() {
        dernierRapport = null;
        resumeImport.setText("");
        tableErreurs.getItems().clear();
        boutonRapport.setDisable(true);
    }

    private void info(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }

    private void erreur(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
