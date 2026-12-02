package com.bibliotheque;
import com.bibliotheque.util.Logger;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class Main extends Application{
    @Override
    public void start(Stage stage) throws IOException {
        Logger.info("Démarrage de l'application");
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/bibliotheque/view/main.fxml"));
        stage.setTitle("Gestion de bibliothèque");
        stage.setScene(new Scene(loader.load(), 1000, 650));
        stage.show();
    }

    @Override
    public void stop() {
        Logger.info("Fermeture de l'application");

    }

    public static void main(String[] args) {
        launch(args);
    }
}
