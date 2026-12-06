package com.bibliotheque.controller;

import com.bibliotheque.dao.AdherentDAO;
import com.bibliotheque.exception.AdherentException;
import com.bibliotheque.model.Adherent;
import com.bibliotheque.service.AdherentService;
import com.bibliotheque.util.Logger;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrôleur JavaFX de l'écran de gestion des adhérents.
 */
public class AdherentController {

    @FXML private TableView<Adherent> tableAdherents;
    @FXML private TableColumn<Adherent, String> colNumero, colNom, colPrenom, colEmail, colTelephone;
    @FXML private TableColumn<Adherent, LocalDate> colDateInscription;
    @FXML private TextField txtNumero, txtNom, txtPrenom, txtEmail, txtTelephone, txtRecherche;
    @FXML private DatePicker dateInscription;

    private final ObservableList<Adherent> donnees = FXCollections.observableArrayList();
    private AdherentService service;

    public void setService(AdherentService service) {
        this.service = service;
        actualiser();
    }

    @FXML
    private void initialize() {
        configurerColonnes();
        tableAdherents.setItems(donnees);
        tableAdherents.setPlaceholder(new Label("Aucun adhérent enregistré."));
        dateInscription.setValue(LocalDate.now());

        if (service == null) {
            try {
                service = new AdherentService(new AdherentDAO());
            } catch (AdherentException e) {
                Logger.erreur("Initialisation de l'écran Adhérents", e);
                afficherErreur(e.getMessage());
            }
        }

        txtRecherche.textProperty().addListener((obs, oldV, newV) -> rechercher());
        tableAdherents.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldV, a) -> remplirFormulaire(a));

        if (service != null) {
            actualiser();
        }
    }

    private void configurerColonnes() {
        colNumero.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumero()));
        colNom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNom()));
        colPrenom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPrenom()));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colTelephone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTelephone()));
        colDateInscription.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDateInscription()));
    }

    @FXML
    private void ajouter() {
        executer(() -> {
            service.ajouter(lireFormulaire());
            vider();
            actualiser();
            informer("Adhérent ajouté avec succès.");
        });
    }

    @FXML
    private void modifier() {
        Adherent selection = tableAdherents.getSelectionModel().getSelectedItem();
        if (selection == null) {
            informer("Sélectionnez un adhérent à modifier.");
            return;
        }
        executer(() -> {
            service.modifier(lireFormulaire());
            vider();
            actualiser();
            informer("Adhérent modifié avec succès.");
        });
    }

    @FXML
    private void supprimer() {
        Adherent selection = tableAdherents.getSelectionModel().getSelectedItem();
        if (selection == null) {
            informer("Sélectionnez un adhérent à supprimer.");
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Supprimer " + selection.getPrenom() + " " + selection.getNom() + " ?",
                ButtonType.YES, ButtonType.NO
        );
        if (confirmation.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            executer(() -> {
                service.supprimer(selection.getNumero());
                vider();
                actualiser();
                informer("Adhérent supprimé avec succès.");
            });
        }
    }

    @FXML
    private void afficherFiche() {
        Adherent selection = tableAdherents.getSelectionModel().getSelectedItem();
        if (selection == null) {
            informer("Sélectionnez un adhérent pour consulter sa fiche.");
            return;
        }

        StringBuilder details = new StringBuilder();
        details.append("Numéro : ").append(selection.getNumero()).append("\n")
                .append("Nom : ").append(selection.getNom()).append("\n")
                .append("Prénom : ").append(selection.getPrenom()).append("\n")
                .append("E-mail : ").append(selection.getEmail()).append("\n")
                .append("Téléphone : ").append(selection.getTelephone()).append("\n")
                .append("Date d'inscription : ").append(selection.getDateInscription()).append("\n")
                .append("Emprunts en cours : ").append(service.getNombreEmpruntsEnCours(selection.getNumero())).append("\n")
                .append("En retard : ").append(service.aUnRetard(selection.getNumero()) ? "Oui" : "Non").append("\n\n")
                .append("Historique des emprunts :\n");

        List<String> historique = service.getHistoriqueEmprunts(selection.getNumero());
        if (historique.isEmpty()) {
            details.append("- Aucun emprunt enregistré.");
        } else {
            for (String ligne : historique) {
                details.append("- ").append(ligne).append("\n");
            }
        }

        TextArea zone = new TextArea(details.toString());
        zone.setEditable(false);
        zone.setWrapText(true);
        zone.setPrefSize(450, 260);

        Alert fiche = new Alert(Alert.AlertType.INFORMATION);
        fiche.setTitle("Fiche adhérent");
        fiche.setHeaderText(selection.getPrenom() + " " + selection.getNom() + " (" + selection.getNumero() + ")");
        fiche.getDialogPane().setContent(zone);
        fiche.showAndWait();
    }

    @FXML
    private void rechercher() {
        actualiser();
    }

    @FXML
    private void afficherTous() {
        txtRecherche.clear();
        actualiser();
    }

    @FXML
    private void viderFormulaire() {
        vider();
    }

    private Adherent lireFormulaire() {
        return new Adherent(
                txtNumero.getText().trim(),
                txtNom.getText().trim(),
                txtPrenom.getText().trim(),
                txtEmail.getText().trim(),
                txtTelephone.getText().trim(),
                dateInscription.getValue()
        );
    }

    private void remplirFormulaire(Adherent a) {
        if (a == null) return;
        txtNumero.setText(a.getNumero());
        txtNom.setText(a.getNom());
        txtPrenom.setText(a.getPrenom());
        txtEmail.setText(a.getEmail());
        txtTelephone.setText(a.getTelephone());
        dateInscription.setValue(a.getDateInscription());
        txtNumero.setDisable(true);
    }

    private void vider() {
        txtNumero.clear();
        txtNom.clear();
        txtPrenom.clear();
        txtEmail.clear();
        txtTelephone.clear();
        dateInscription.setValue(LocalDate.now());
        txtNumero.setDisable(false);
        tableAdherents.getSelectionModel().clearSelection();
    }

    private void actualiser() {
        executer(() -> {
            tableAdherents.getSelectionModel().clearSelection();
            String motCle = txtRecherche.getText();
            List<Adherent> liste = (motCle == null || motCle.isBlank())
                    ? service.listerTous()
                    : service.rechercher(motCle);
            donnees.clear();
            donnees.addAll(liste);
            tableAdherents.refresh();
        });
    }

    @FunctionalInterface
    private interface Action {
        void executer() throws AdherentException;
    }

    private void executer(Action action) {
        try {
            if (service == null) {
                throw new IllegalStateException("Service non initialisé.");
            }
            action.executer();
        } catch (AdherentException | IllegalStateException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void informer(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }

    private void afficherErreur(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}