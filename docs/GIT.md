# Travailler en équipe avec Git — DentaCare

## Branches
| Branche | Propriétaire | Module |
|---|---|---|
| `main` | équipe | version stable, jamais de travail direct |
| `youssef` | Youssef Ragragui | M1 Authentification |
| `ilyass` | Ilyass Eloubbadi | M2 Patients |
| `rym` | Rym Errahoui | M3 Agenda et rendez-vous |
| `ahmed-youness` | Ahmed Youness Hamdoun | M4 Finance |
| `mohamed` | Mohamed Jabbara | M5 Statistiques |
| `najdine` | Najdine Okhita (coordinateur) | M6 Accueil et assemblage |

Règle de l'enseignant : chaque membre travaille sur **sa propre branche**, séparée de `main`.

## Mise en place (une seule fois)
1. Le coordinateur (Najdine) crée un dépôt **vide** sur GitHub (ex. `dentacare`) et ajoute les cinq autres dans *Settings → Collaborators*.
2. Il exécute, depuis le dossier du projet : `scripts/publier-sur-github.sh <url-du-depot>` (Windows : `scripts\publier-sur-github.bat <url>`).
3. Chaque membre : `git clone <url>` puis `git checkout <leur-branche>`.

## Au quotidien
```
git checkout <ma-branche>
git pull origin main            # récupérer le travail des autres
# ... coder, tester (mvn test) ...
git add -A
git commit -m "feat(patients): recherche par téléphone"
git push origin <ma-branche>
```
Quand une fonctionnalité est finie : ouvrir une **Pull Request** `<ma-branche>` → `main` sur GitHub, un autre membre relit, puis on fusionne.

## Conventions
- Messages de commit : `feat:`, `fix:`, `docs:`, `test:`, `refactor:` + courte description.
- Un commit = une idée. On ne pousse jamais un code qui ne compile pas (`mvn clean compile`).
- Fichier `db.local.properties` (mot de passe MySQL personnel) : jamais commité (déjà dans `.gitignore`).
- Conflit : on récupère `main`, on résout dans sa branche, on relance les tests, puis on pousse.
