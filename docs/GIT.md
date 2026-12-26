# Travailler en équipe avec Git — DentaCare

## Branches
| Branche | Propriétaire | Rôle |
|---|---|---|
| `main` | équipe | version stable, jamais de travail direct |
| `najdine` | Najdine | travail personnel |
| `rym` | Rym | travail personnel |
| `othmane` | Othmane | travail personnel |
| `saad` | Saad | travail personnel |

Règle de l'enseignant : chaque membre travaille sur **sa propre branche**, séparée de `main`.

## Mise en place (une seule fois)
1. Un membre crée un dépôt **vide** sur GitHub (ex. `dentacare`) et ajoute les trois autres dans *Settings → Collaborators*.
2. Ce membre exécute, depuis le dossier du projet : `scripts/publier-sur-github.sh <url-du-depot>` (Windows : `scripts\publier-sur-github.bat <url>`).
3. Les autres : `git clone <url>` puis `git checkout <leur-branche>`.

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
