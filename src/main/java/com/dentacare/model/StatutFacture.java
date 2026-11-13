package com.dentacare.model;

/** Statut d'une facture (règle de gestion RG8). */
public enum StatutFacture {
    IMPAYEE("Impayée"),
    PARTIELLE("Partielle"),
    PAYEE("Payée");

    private final String libelle;

    StatutFacture(String libelle) {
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
