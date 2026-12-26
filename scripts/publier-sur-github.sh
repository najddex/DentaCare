#!/usr/bin/env bash
# Publie le dépôt DentaCare (main + une branche par membre) sur un dépôt GitHub VIDE.
# Usage :  ./scripts/publier-sur-github.sh https://github.com/<compte>/dentacare.git
set -e
[ -z "$1" ] && { echo "Usage : $0 <url-du-depot-github>"; exit 1; }
git remote remove origin 2>/dev/null || true
git remote add origin "$1"
git push -u origin main najdine rym othmane saad
echo "OK : main + branches najdine, rym, othmane, saad publiées sur $1"
