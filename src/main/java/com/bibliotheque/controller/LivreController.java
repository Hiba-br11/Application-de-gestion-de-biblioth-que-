package com.bibliotheque.controller;

import com.bibliotheque.exception.BibliothequeException;
import com.bibliotheque.model.Livre;
import com.bibliotheque.service.LivreService;
import com.bibliotheque.util.Logger;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Locale;

public class LivreController {

    @FXML private TableView<Livre> tableLivres;
    @FXML private TableColumn<Livre, String> colIsbn;
    @FXML private TableColumn<Livre, String> colTitre;
    @FXML private TableColumn<Livre, String> colAuteur;
    @FXML private TableColumn<Livre, String> colCategorie;
    @FXML private TableColumn<Livre, Number> colAnnee;
    @FXML private TableColumn<Livre, Number> colTotal;
    @FXML private TableColumn<Livre, Number> colDisponibles;
    @FXML private TextField txtRecherche;
    @FXML private TextField txtIsbn;
    @FXML private TextField txtTitre;
    @FXML private TextField txtAuteur;
    @FXML private TextField txtCategorie;
    @FXML private TextField txtAnnee;
    @FXML private TextField txtTotal;
    @FXML private TextField txtDisponibles;

    private final ObservableList<Livre> donnees = FXCollections.observableArrayList();
    private LivreService service;

    public void setService(LivreService service) {
        this.service = service;
        actualiser();
    }

    @FXML
    private void initialize() {
        configurerColonnes();
        tableLivres.setItems(donnees);
        tableLivres.setPlaceholder(new Label("Aucun livre enregistré."));

        if (service == null) {
            try {
                service = new LivreService();
            } catch (RuntimeException e) {
                Logger.erreur("Initialisation du service Livre impossible", e);
                afficherErreur("Impossible d'initialiser le module Livres.");
            }
        }

        txtRecherche.textProperty().addListener((obs, oldV, newV) -> rechercher());
        tableLivres.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldV, selection) -> remplirFormulaire(selection));

        if (service != null) {
            actualiser();
        }
    }

    private void configurerColonnes() {
        colIsbn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIsbn()));
        colTitre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitre()));
        colAuteur.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAuteur()));
        colCategorie.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategorie()));
        colAnnee.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getAnnee()));
        colTotal.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getExemplairesTotal()));
        colDisponibles.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getExemplairesDisponibles()));
    }

    @FXML
    private void ajouter() {
        executer(() -> {
            service.ajouter(lireFormulaire());
            vider();
            actualiser();
            informer("Livre ajouté avec succès.");
        });
    }

    @FXML
    private void modifier() {
        Livre selection = tableLivres.getSelectionModel().getSelectedItem();
        if (selection == null) {
            informer("Sélectionnez un livre à modifier.");
            return;
        }
        executer(() -> {
            service.modifier(lireFormulaire());
            vider();
            actualiser();
            informer("Livre modifié avec succès.");
        });
    }

    @FXML
    private void supprimer() {
        Livre selection = tableLivres.getSelectionModel().getSelectedItem();
        if (selection == null) {
            informer("Sélectionnez un livre à supprimer.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Supprimer le livre « " + selection.getTitre() + " » (" + selection.getIsbn() + ") ?",
                ButtonType.YES, ButtonType.NO);
        if (confirmation.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            executer(() -> {
                service.supprimer(selection.getIsbn());
                vider();
                actualiser();
                informer("Livre supprimé avec succès.");
            });
        }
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

    private Livre lireFormulaire() throws BibliothequeException {
        String isbn = txtIsbn.getText() == null ? "" : txtIsbn.getText().trim();
        String titre = txtTitre.getText() == null ? "" : txtTitre.getText().trim();
        String auteur = txtAuteur.getText() == null ? "" : txtAuteur.getText().trim();
        String categorie = txtCategorie.getText() == null ? "" : txtCategorie.getText().trim();
        int annee = lireEntier(txtAnnee.getText(), "L'année doit être un nombre entier.");
        int total = lireEntier(txtTotal.getText(), "Le total d'exemplaires doit être un nombre entier.");
        int disponibles = lireEntier(txtDisponibles.getText(), "Le nombre d'exemplaires disponibles doit être un nombre entier.");
        return new Livre(isbn, titre, auteur, categorie, annee, total, disponibles);
    }

    private int lireEntier(String valeur, String messageErreur) throws BibliothequeException {
        if (valeur == null || valeur.isBlank()) {
            throw new BibliothequeException(messageErreur);
        }
        try {
            return Integer.parseInt(valeur.trim());
        } catch (NumberFormatException e) {
            throw new BibliothequeException(messageErreur);
        }
    }

    private void remplirFormulaire(Livre livre) {
        if (livre == null) {
            return;
        }
        txtIsbn.setText(livre.getIsbn());
        txtTitre.setText(livre.getTitre());
        txtAuteur.setText(livre.getAuteur());
        txtCategorie.setText(livre.getCategorie());
        txtAnnee.setText(String.valueOf(livre.getAnnee()));
        txtTotal.setText(String.valueOf(livre.getExemplairesTotal()));
        txtDisponibles.setText(String.valueOf(livre.getExemplairesDisponibles()));
        txtIsbn.setDisable(true);
    }

    private void vider() {
        txtIsbn.clear();
        txtTitre.clear();
        txtAuteur.clear();
        txtCategorie.clear();
        txtAnnee.clear();
        txtTotal.clear();
        txtDisponibles.clear();
        txtIsbn.setDisable(false);
        tableLivres.getSelectionModel().clearSelection();
    }

    private void actualiser() {
        executer(() -> {
            String motCle = txtRecherche.getText();
            List<Livre> livres = service.listerTous();
            donnees.clear();
            if (motCle == null || motCle.isBlank()) {
                donnees.addAll(livres);
            } else {
                String q = motCle.trim().toLowerCase(Locale.ROOT);
                for (Livre livre : livres) {
                    if (contient(livre.getIsbn(), q)
                            || contient(livre.getTitre(), q)
                            || contient(livre.getAuteur(), q)
                            || contient(livre.getCategorie(), q)) {
                        donnees.add(livre);
                    }
                }
            }
            tableLivres.refresh();
        });
    }

    private boolean contient(String valeur, String recherche) {
        return valeur != null && valeur.toLowerCase(Locale.ROOT).contains(recherche);
    }

    @FunctionalInterface
    private interface Action {
        void executer() throws BibliothequeException;
    }

    private void executer(Action action) {
        try {
            if (service == null) {
                throw new IllegalStateException("Service des livres non initialisé.");
            }
            action.executer();
        } catch (BibliothequeException e) {
            afficherErreur(e.getMessage());
        } catch (RuntimeException e) {
            Logger.erreur("Erreur inattendue dans l'écran Livres", e);
            afficherErreur("Une erreur inattendue s'est produite.");
        }
    }

    private void informer(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }

    private void afficherErreur(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
