package com.dentacare.model;

/** Mode de règlement d'un paiement. */
public enum ModePaiement {
    ESPECES("Espèces"),
    CARTE("Carte"),
    CHEQUE("Chèque"),
    VIREMENT("Virement");

    private final String libelle;

    ModePaiement(String libelle) {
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
