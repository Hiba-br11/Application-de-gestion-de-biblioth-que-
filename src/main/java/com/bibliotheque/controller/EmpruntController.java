package com.bibliotheque.controller;

import com.bibliotheque.dao.AdherentDAO;
import com.bibliotheque.dao.EmpruntDAO;
import com.bibliotheque.exception.AdherentException;
import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Adherent;
import com.bibliotheque.model.Emprunt;
import com.bibliotheque.model.Livre;
import com.bibliotheque.service.AdherentService;
import com.bibliotheque.service.EmpruntService;
import com.bibliotheque.service.LivreService;
import com.bibliotheque.util.Logger;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Contrôleur de l'écran « Emprunts et retours » : uniquement de la logique d'interface. */
public class EmpruntController {

    @FXML private ComboBox<Adherent> cbAdherent;
    @FXML private ComboBox<Livre> cbLivre;
    @FXML private Button btnEmprunter;
    @FXML private Button btnRetourner;
    @FXML private TableView<Emprunt> tableEnCours;
    @FXML private TableView<Emprunt> tableHistorique;
    @FXML private TextField tfFiltreAdherent;
    @FXML private TextField tfFiltreIsbn;
    @FXML private DatePicker dpDebut;
    @FXML private DatePicker dpFin;

    private EmpruntService empruntService;
    private LivreService livreService;
    private AdherentService adherentService;

    @FXML
    public void initialize() {
        livreService = new LivreService();
        try { 
        	adherentService = new AdherentService(new AdherentDAO()); 
        } catch (AdherentException e) { 
        				throw new RuntimeException(e); }
        empruntService = new EmpruntService(new EmpruntDAO(), livreService, adherentService);

        cbAdherent.setConverter(new StringConverter<>() {
            @Override public String toString(Adherent a) {
                return a == null ? "" : a.getNumero() + " - " + a.getPrenom() + " " + a.getNom();
            }
            @Override public Adherent fromString(String s) { return null; }
        });
        cbLivre.setConverter(new StringConverter<>() {
            @Override public String toString(Livre l) {
                return l == null ? "" : l.getIsbn() + " - " + l.getTitre();
            }
            @Override public Livre fromString(String s) { return null; }
        });

        configurerColonnes(tableEnCours, true);
        configurerColonnes(tableHistorique, false);

        // Retards surlignés
        tableEnCours.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(Emprunt e, boolean vide) {
                super.updateItem(e, vide);
                setStyle(!vide && e != null && e.estEnRetard(LocalDate.now())
                    ? "-fx-background-color: #ffcdd2;" : "");
            }
        });

        rafraichir();
    }

    @FXML
    private void onEmprunter() {
        Adherent adherent = cbAdherent.getValue();
        Livre livre = cbLivre.getValue();
        if (adherent == null || livre == null) {
            alerte(Alert.AlertType.WARNING, "Sélectionnez un adhérent et un livre.");
            return;
        }
        try {
            Emprunt e = empruntService.enregistrerEmprunt(livre.getIsbn(), adherent.getNumero());
            alerte(Alert.AlertType.INFORMATION,
                "Emprunt enregistré. Retour prévu le " + e.getDateRetourPrevue() + ".");
        } catch (BibliothequeException ex) {
            alerte(Alert.AlertType.ERROR, ex.getMessage());
        } catch (RuntimeException ex) {
            erreurInattendue(ex);
        }
        rafraichir();
    }

    @FXML
    private void onRetourner() {
        Emprunt selection = tableEnCours.getSelectionModel().getSelectedItem();
        if (selection == null) {
            alerte(Alert.AlertType.WARNING, "Sélectionnez un emprunt à retourner.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
            "Enregistrer le retour de l'emprunt n° " + selection.getId() + " ?", ButtonType.YES, ButtonType.NO);
        if (confirmation.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            empruntService.enregistrerRetour(selection.getId());
        } catch (BibliothequeException ex) {
            alerte(Alert.AlertType.ERROR, ex.getMessage());
        } catch (RuntimeException ex) {
            erreurInattendue(ex);
        }
        rafraichir();
    }

    @FXML
    private void onFiltrer() {
        try {
            tableHistorique.setItems(FXCollections.observableArrayList(
                empruntService.historique(tfFiltreAdherent.getText(), tfFiltreIsbn.getText(),
                    dpDebut.getValue(), dpFin.getValue())));
        } catch (BibliothequeException ex) {
            alerte(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    @FXML
    private void onReinitialiser() {
        tfFiltreAdherent.clear();
        tfFiltreIsbn.clear();
        dpDebut.setValue(null);
        dpFin.setValue(null);
        onFiltrer();
    }

    private void rafraichir() {
        try {
            cbAdherent.setItems(FXCollections.observableArrayList(adherentService.listerTous()));
            List<Livre> disponibles = livreService.listerTous().stream()
                .filter(l -> l.getExemplairesDisponibles() > 0).collect(Collectors.toList());
            cbLivre.setItems(FXCollections.observableArrayList(disponibles));
            tableEnCours.setItems(FXCollections.observableArrayList(empruntService.listerEnCours()));
            onFiltrer();
        } catch (BibliothequeException ex) {
            alerte(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    private void configurerColonnes(TableView<Emprunt> table, boolean enCours) {
        table.getColumns().add(colonne("N°", e -> String.valueOf(e.getId())));
        table.getColumns().add(colonne("ISBN", Emprunt::getIsbnLivre));
        table.getColumns().add(colonne("Adhérent", Emprunt::getNumeroAdherent));
        table.getColumns().add(colonne("Emprunté le", e -> e.getDateEmprunt().toString()));
        table.getColumns().add(colonne("Retour prévu", e -> e.getDateRetourPrevue().toString()));
        if (enCours) {
            table.getColumns().add(colonne("Jours de retard",
                e -> String.valueOf(e.joursDeRetard(LocalDate.now()))));
        } else {
            table.getColumns().add(colonne("Rendu le",
                e -> e.getDateRetourReelle() == null ? "—" : e.getDateRetourReelle().toString()));
        }
    }

    private TableColumn<Emprunt, String> colonne(String titre, Function<Emprunt, String> valeur) {
        TableColumn<Emprunt, String> c = new TableColumn<>(titre);
        c.setCellValueFactory(cd -> new SimpleStringProperty(valeur.apply(cd.getValue())));
        return c;
    }

    private void alerte(Alert.AlertType type, String message) {
        new Alert(type, message).showAndWait();
    }

    private void erreurInattendue(RuntimeException ex) {
        Logger.erreur("Erreur inattendue (emprunts) : " + ex);
        alerte(Alert.AlertType.ERROR, "Une erreur inattendue est survenue. Consultez le journal.");
    }
}
