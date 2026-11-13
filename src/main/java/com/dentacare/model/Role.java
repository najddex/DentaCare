package com.dentacare.model;

/** Rôle d'un utilisateur du cabinet. */
public enum Role {
    ADMIN("Administrateur"),
    DENTISTE("Dentiste"),
    SECRETAIRE("Secrétaire");

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
