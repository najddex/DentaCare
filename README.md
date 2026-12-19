# DentaCare

Application **de bureau** de gestion de cabinet dentaire — Java 17, **Swing** (+ FlatLaf pour les thèmes clair/sombre), **JDBC + pattern DAO**, MySQL 8.

> ⚠️ **Spring Boot est interdit** (consigne du prof). Interface = Swing uniquement. Pas de JavaFX, pas de framework web.

## Prérequis
- JDK 17+
- Maven 3.9+
- MySQL 8 (ou MariaDB 10.6+)

## Base de données
**Rien à importer à la main** : au premier clic sur « Se connecter », l'application crée la base `dentacare`, les tables
(`sql/schema.sql`), migre une base du Sprint 1 si besoin et charge les données de démonstration (`sql/seed.sql`) si elle est vide.
Il suffit que MySQL/MariaDB (XAMPP) soit démarré. Vos données ne sont jamais écrasées.

Mot de passe MySQL / autre port : créez `db.local.properties` à la racine (ignoré par git) :
```properties
dataSource.url=jdbc:mysql://localhost:3306/dentacare?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
dataSource.user=root
dataSource.pass=mon_mot_de_passe
```
(les anciennes clés `db.url / db.user / db.password` fonctionnent toujours). Les schémas SQL restent importables à la main si vous préférez.

## Lancer
```bash
mvn test              # tests unitaires
mvn clean compile exec:java   # lance l'application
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
- `com.dentacare.config` : **IoC par Reflection** (`ApplicationContext`), `AppConfig`, `JdbcConnectionFactory` ; les classes DAO/services sont déclarées dans `src/main/resources/application.properties` et instanciées par `Class.forName` + `getDeclaredConstructor().newInstance()` (injection par constructeur, sans framework)
- `dao.jdbc.RowMappers` : ORM manuel ResultSet -> objets ; `JdbcUtil` : requêtes préparées et transactions
- `AppContext` : façade de l'interface vers l'`ApplicationContext`

## Feuille de route (sprints)
| Sprint | Module | État |
|---|---|---|
| 1 | Auth (connexion, rôles, utilisateurs) | ✅ fait |
| 2 | Patient (CRUD, recherche, archivage, dossier) | ✅ fait |
| 3 | Agenda / RDV (conflits, statuts, jour/semaine, actes réalisés) | ✅ fait |
| 4 | Finance (catalogue, factures, paiements, impayés) | ✅ fait (export PDF FIN-6 : à faire) |
| 5 | Statistiques (KPI, CA mensuel, actes fréquents, export CSV) | ✅ fait |

## Ajouter un module
1. Écrire/compléter l'implémentation `dao/jdbc/XxxDaoJdbc` (l'interface existe déjà).
2. Créer `service/XxxService` + tests.
3. Créer `ui/XxxPanel`, puis remplacer le placeholder dans `MainFrame.enregistrerModules()` (une ligne par module → peu de conflits de merge).
4. Déclarer les classes dans `application.properties` (`dao.*` / `service.*`) et ajouter un accesseur dans `AppContext`.

## Git
Voir [docs/GIT.md](docs/GIT.md) : **une branche par membre**, jamais de commit direct sur `main`.
