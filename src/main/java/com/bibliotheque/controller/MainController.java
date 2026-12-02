package com.bibliotheque.controller;
import com.bibliotheque.util.Logger;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class MainController {

    private static final String DOSSIER_VUES = "/com/bibliotheque/view/";

    @FXML private StackPane contenu;

    @FXML private void afficherLivres()       { afficher("Livres", "livres.fxml"); }
    @FXML private void afficherAdherents()    { afficher("Adhérents", "adherents.fxml"); }
    @FXML private void afficherEmprunts()     { afficher("Emprunts / Retours", "emprunts.fxml"); }
    @FXML private void afficherImportExport() { afficher("Import / Export", "importexport.fxml"); }
    @FXML private void afficherRapports()     { afficher("Rapports", "rapports.fxml"); }
    @FXML private void afficherSauvegarde()   { afficher("Sauvegarde", "sauvegarde.fxml"); }
    @FXML private void afficherParametres()   { afficher("Paramètres", "parametres.fxml"); }

    private void afficher(String titre, String fichierFxml) {
        URL url = getClass().getResource(DOSSIER_VUES + fichierFxml);
        if (url == null) {
            contenu.getChildren().setAll(
                    new Label("Module « " + titre + " » : bientôt disponible"));
            return;
        }
        try {
            Node vue = FXMLLoader.load(url);
            contenu.getChildren().setAll(vue);
            Logger.info("Écran affiché : " + titre);
        } catch (IOException e) {
            Logger.erreur("Chargement de l'écran " + titre, e);
            new Alert(Alert.AlertType.ERROR,
                    "Impossible d'afficher l'écran « " + titre + " ».").showAndWait();
        }
    }
}
