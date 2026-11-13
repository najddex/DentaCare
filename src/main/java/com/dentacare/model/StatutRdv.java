package com.dentacare.model;

/** Statut d'un rendez-vous. */
public enum StatutRdv {
    PLANIFIE("Planifié"),
    CONFIRME("Confirmé"),
    TERMINE("Terminé"),
    ANNULE("Annulé"),
    ABSENT("Absent");

    private final String libelle;

    StatutRdv(String libelle) {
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
