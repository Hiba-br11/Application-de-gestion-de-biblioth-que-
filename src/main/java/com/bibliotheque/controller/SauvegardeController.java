package com.bibliotheque.controller;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.service.BackupService;

import java.nio.file.Path;
import java.util.Optional;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;

/** Contrôleur de l'écran de sauvegarde et de restauration (sauvegarde.fxml). */
public class SauvegardeController {

    @FXML private ListView<Path> listeSauvegardes;

    private final BackupService service = new BackupService();

    @FXML
    private void initialize() {
        listeSauvegardes.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Path p, boolean vide) {
                super.updateItem(p, vide);
                setText(vide || p == null ? null : p.getFileName().toString());
            }
        });
        rafraichir();
    }

    @FXML
    private void sauvegarderMaintenant() {
        try {
            service.creerSauvegarde();
            service.nettoyerAnciennes();
            rafraichir();
            new Alert(Alert.AlertType.INFORMATION, "Sauvegarde créée.").showAndWait();
        } catch (BibliothequeException e) {
            afficherErreur(e);
        }
    }

    @FXML
    private void restaurer() {
        Path choix = listeSauvegardes.getSelectionModel().getSelectedItem();
        if (choix == null) {
            new Alert(Alert.AlertType.WARNING, "Sélectionnez une sauvegarde.").showAndWait();
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Remplacer les données actuelles par « " + choix.getFileName() + " » ?",
                ButtonType.OK, ButtonType.CANCEL);
        Optional<ButtonType> reponse = confirmation.showAndWait();
        if (reponse.isEmpty() || reponse.get() != ButtonType.OK) {
            return;
        }
        try {
            service.restaurer(choix);
            new Alert(Alert.AlertType.INFORMATION, "Données restaurées.").showAndWait();
        } catch (BibliothequeException e) {
            afficherErreur(e);
        }
    }

    private void rafraichir() {
        try {
            listeSauvegardes.getItems().setAll(service.listerSauvegardes());
        } catch (BibliothequeException e) {
            afficherErreur(e);
        }
    }

    private void afficherErreur(BibliothequeException e) {
        new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
    }
}