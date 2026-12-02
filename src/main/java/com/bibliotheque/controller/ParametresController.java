package com.bibliotheque.controller;
import com.bibliotheque.util.AppConfig;
import com.bibliotheque.util.Logger;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;

public class ParametresController {

    @FXML private TextField champDuree;
    @FXML private TextField champMax;
    @FXML private TextField champBackups;

    @FXML
    private void initialize() {
        champDuree.setText(String.valueOf(AppConfig.getDureeEmpruntJours()));
        champMax.setText(String.valueOf(AppConfig.getMaxEmprunts()));
        champBackups.setText(String.valueOf(AppConfig.getBackupsConserves()));
    }

    @FXML
    private void enregistrer() {
        try {
            int duree = Integer.parseInt(champDuree.getText().trim());
            int max = Integer.parseInt(champMax.getText().trim());
            int backups = Integer.parseInt(champBackups.getText().trim());
            if (duree < 1 || max < 1 || backups < 1) {
                throw new NumberFormatException("valeur négative ou nulle");
            }
            AppConfig.set("duree.emprunt.jours", String.valueOf(duree));
            AppConfig.set("max.emprunts", String.valueOf(max));
            AppConfig.set("backups.conserves", String.valueOf(backups));
            AppConfig.sauvegarder();
            Logger.info("Paramètres modifiés");
            new Alert(Alert.AlertType.INFORMATION, "Paramètres enregistrés.").showAndWait();
        } catch (NumberFormatException e) {
            new Alert(Alert.AlertType.WARNING,
                    "Saisissez des nombres entiers strictement positifs.").showAndWait();
        }
    }
}
