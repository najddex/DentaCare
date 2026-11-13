# Workflow Git

Règle du prof : **chaque membre travaille sur sa propre branche**, séparée de `main`.

| Membre | Branche |
|---|---|
| Najdine | `najdine` |
| Rym | `rym` |
| Othmane | `othmane` |
| Saad | `saad` |

## Règles
- **Jamais de commit direct sur `main`.**
- Chacun ne commit que sur sa branche.
- Le code arrive dans `main` par merge (Pull Request relue par un autre membre).
- Ne jamais commiter `db.local.properties` (mot de passe MySQL perso).

## Démarrage
```bash
git clone <url-du-depot>
git checkout najdine          # votre branche
```

## Au quotidien
```bash
git checkout najdine
git pull origin main --no-rebase   # récupérer le travail des autres
# ... coder ...
git add .
git commit -m "feat(patient): recherche par nom"
git push origin najdine
```

## Intégrer dans main
Pull Request `najdine -> main` sur GitHub/GitLab, relue par un autre membre, puis merge. Ensuite tout le monde refait `git pull origin main`.

## Messages de commit
`type(module): description` — types : `feat`, `fix`, `docs`, `test`, `refactor`.
Ex. : `feat(agenda): détection des chevauchements de RDV`.
