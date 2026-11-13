# DentaCare

Application **de bureau** de gestion de cabinet dentaire — Java 17, **Swing** (+ FlatLaf pour les thèmes clair/sombre), **JDBC + pattern DAO**, MySQL 8.

> ⚠️ **Spring Boot est interdit** (consigne du prof). Interface = Swing uniquement. Pas de JavaFX, pas de framework web.

## Prérequis
- JDK 17+
- Maven 3.9+
- MySQL 8 (ou MariaDB 10.6+)

## Installation de la base
```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/seed.sql
```
Si votre MySQL a un mot de passe / un autre port : créez `db.local.properties` à la racine (ignoré par git) :
```properties
db.url=jdbc:mysql://localhost:3306/dentacare?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
db.user=root
db.password=mon_mot_de_passe
```

## Lancer
```bash
mvn test              # tests unitaires
mvn exec:java         # lance l'application
mvn package           # génère target/dentacare.jar  ->  java -jar target/dentacare.jar
mvn verify -Ddentacare.it=true   # + tests d'intégration JDBC (base requise)
```

## Comptes de démonstration
| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `admin` | `Admin@123` | Administrateur |
| `dr.karim` | `Dentiste@123` | Dentiste |
| `secretaire.nadia` | `Secretaire@123` | Secrétaire |

## Architecture (couches)
```
ui (Swing)  ->  service  ->  dao (interfaces)  ->  dao.jdbc (JDBC)  ->  MySQL
                  |
               model / exception / security / util
```
- `com.dentacare.model` : entités et énumérations
- `com.dentacare.dao` : **interfaces DAO** ; `dao.jdbc` : implémentations JDBC (PreparedStatement)
- `com.dentacare.service` : logique métier et règles de gestion
- `com.dentacare.security` : `Session`, `Permission` (matrice des droits du cahier des charges)
- `com.dentacare.ui` : fenêtres Swing, thème (charte graphique)
- `AppContext` : câblage des dépendances (injection par constructeur, sans framework)

## Feuille de route (sprints)
| Sprint | Module | État |
|---|---|---|
| 1 | Auth (connexion, rôles, utilisateurs) | ✅ fait |
| 2 | Patient | à faire |
| 3 | Agenda / RDV | à faire |
| 4 | Finance | à faire |
| 5 | Statistiques | à faire |

## Ajouter un module
1. Écrire/compléter l'implémentation `dao/jdbc/XxxDaoJdbc` (l'interface existe déjà).
2. Créer `service/XxxService` + tests.
3. Créer `ui/XxxPanel`, puis remplacer le placeholder dans `MainFrame.enregistrerModules()` (une ligne par module → peu de conflits de merge).
4. Brancher le DAO/service dans `AppContext`.

## Git
Voir [docs/GIT.md](docs/GIT.md) : **une branche par membre**, jamais de commit direct sur `main`.
