package com.bibliotheque;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.service.BackupService;
import com.bibliotheque.util.Logger;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        Logger.info("Démarrage de l'application");
        verifierDonnees();
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/bibliotheque/view/main.fxml"));
        stage.setTitle("Gestion de bibliothèque");
        stage.setScene(new Scene(loader.load(), 1000, 650));
        stage.show();
    }

    /** F-S5 : si des données manquent et qu'une sauvegarde existe, propose de la restaurer. */
    private void verifierDonnees() {
        BackupService backup = new BackupService();
        try {
            if (backup.donneesPresentes()) return;
            Optional<Path> derniere = backup.derniereSauvegarde();
            if (derniere.isEmpty()) return;
            Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                    "Des fichiers de données sont absents ou vides. Restaurer la dernière sauvegarde ("
                    + derniere.get().getFileName() + ") ?", ButtonType.YES, ButtonType.NO);
            if (a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
                backup.restaurer(derniere.get());
            }
        } catch (BibliothequeException e) {
            Logger.erreur("Vérification des données au démarrage", e);
        }
    }

    /** F-S2 : sauvegarde automatique à la fermeture. */
    @Override
    public void stop() {
        Logger.info("Fermeture de l'application");
        if (Files.isDirectory(Paths.get("data"))) {
            try {
                BackupService backup = new BackupService();
                backup.creerSauvegarde();
                backup.nettoyerAnciennes();
            } catch (BibliothequeException e) {
                Logger.erreur("Sauvegarde à la fermeture", e);
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}