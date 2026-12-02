# Gestion de bibliothèque : Java & JavaFX

Application de bureau permettant de gérer les **livres**, les **adhérents** et les **emprunts** d'une bibliothèque.
Il n'y a **pas de base de données** : toutes les informations sont enregistrées dans des fichiers, afin d'exploiter les notions de **Java I/O**.

## Fonctionnalités

- **Livres** : ajouter, modifier, supprimer, rechercher, consulter la liste des livres disponibles.
- **Adhérents** : inscrire, modifier, supprimer, consulter la fiche et l'historique.
- **Emprunts et retours** : enregistrer un emprunt, gérer les retours, détecter les retards.
- **Import / Export CSV** : importer une liste de livres, exporter les livres, adhérents et emprunts.
- **Rapports** : inventaire, emprunts en cours, retards, statistiques.
- **Sauvegarde et restauration** : archives `.zip` horodatées, récupération des données en cas de problème.
- **Paramètres** : durée d'emprunt, nombre maximal d'emprunts, nombre de sauvegardes conservées.

## Technologies

| Élément | Choix |
|---|---|
| Langage | Java 17 ou supérieur |
| Interface | JavaFX 17 (FXML) |
| Build | Maven |
| Persistance | Fichiers CSV et `.properties` (`java.io` / `java.nio.file`) |
| Tests | JUnit 5 |

## Prérequis

- **JDK 17** ou supérieur
- **Maven 3.8** ou supérieur
- Une connexion internet lors du premier lancement (téléchargement des dépendances)

Vérification :

```bash
java -version
mvn -version
```

## Installation et lancement

```bash
# 1. Cloner le dépôt
git clone <url-du-depot>
cd bibliotheque

# 2. Lancer l'application
mvn javafx:run
```

Pour lancer les tests :

```bash
mvn test
```

> Dans IntelliJ : clic droit sur `pom.xml`, puis *Maven*, puis *Reload project* si des lignes apparaissent en rouge.

## Structure du projet

```
bibliotheque/
├── pom.xml
├── README.md
├── src/main/
│   ├── java/com/bibliotheque/
│   │   ├── Main.java
│   │   ├── model/        Livre, Adherent, Emprunt
│   │   ├── dao/          lecture et écriture des fichiers
│   │   ├── service/      règles de gestion
│   │   ├── controller/   contrôleurs JavaFX
│   │   ├── exception/    exceptions métier (BibliothequeException, ...)
│   │   └── util/         Logger, AppConfig, CsvUtils
│   └── resources/com/bibliotheque/view/   fichiers FXML
└── src/test/java/        tests JUnit
```

Architecture en couches (MVC) :
**contrôleur** (interface) → **service** (règles de gestion) → **DAO** (accès aux fichiers).
Seuls les DAO lisent et écrivent les fichiers de données.

## Fichiers générés à l'exécution

Ces dossiers sont créés automatiquement et ne sont **pas** versionnés (voir `.gitignore`) :

```
data/
├── livres.csv
├── adherents.csv
├── emprunts.csv
└── config.properties
backups/      archives de sauvegarde (.zip)
exports/      fichiers exportés
rapports/     rapports générés
logs/app.log  journal d'activité
```

## Format des fichiers CSV

Séparateur `;`, encodage **UTF-8**, première ligne = en-tête, dates au format `yyyy-MM-dd`.

**livres.csv**

```
isbn;titre;auteur;categorie;annee;exemplairesTotal;exemplairesDisponibles
```

**adherents.csv**

```
numero;nom;prenom;email;telephone;dateInscription
```

**emprunts.csv**

```
id;isbnLivre;numeroAdherent;dateEmprunt;dateRetourPrevue;dateRetourReelle
```

`dateRetourReelle` est vide tant que le livre n'est pas rendu.

Format attendu pour **l'import de livres** :

```
isbn;titre;auteur;categorie;annee;exemplaires
9782070368228;Le Petit Prince;Antoine de Saint-Exupéry;Roman;1943;3
```

## Configuration

Le fichier `data/config.properties` est créé au premier lancement :

```properties
duree.emprunt.jours=14
max.emprunts=3
backups.conserves=5
```

Ces valeurs sont modifiables depuis l'écran **Paramètres** de l'application.

## Utilitaires communs

```java
// Journal d'activité (logs/app.log)
Logger.info("Livre ajouté : " + isbn);
Logger.erreur("Lecture impossible", exception);

// Paramètres
int jours = AppConfig.getDureeEmpruntJours();
int max = AppConfig.getMaxEmprunts();
```

## Équipe et répartition

| Membre | Rôle | Module |
|---|---|---|
| Hiba | Cheffe de projet | Fenêtre principale, paramètres, journalisation, intégration |
| Eya | Développeuse | Livres |
| Meriem Chaabene | Développeuse | Adhérents |
| Meriem Boukadida | Développeuse | Emprunts et retours |
| Haithem | Développeur | Import / Export CSV |
| Hanen | Développeuse | Sauvegarde, restauration et rapports |








