package com.dentacare.security;

import com.dentacare.exception.AccessDeniedException;
import com.dentacare.model.Utilisateur;

/** Utilisateur actuellement connecté et contrôle des droits. */
public class Session {

    private volatile Utilisateur utilisateur;

    public void ouvrir(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public void fermer() {
        this.utilisateur = null;
    }

    public boolean estOuverte() {
        return utilisateur != null;
    }

    /** Utilisateur connecté, ou null si personne n'est connecté. */
    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public boolean peut(Permission permission) {
        Utilisateur u = utilisateur;
        return u != null && permission.autorise(u.getRole());
    }

    /** Vérifie le droit avant une action (appelé par la couche service). */
    public void exiger(Permission permission) {
        if (!peut(permission)) {
            throw new AccessDeniedException("Vous n'avez pas le droit d'effectuer cette action.");
        }
    }
}
