package com.dentacare.model;

import java.math.BigDecimal;

/** Acte du catalogue (consultation, détartrage, extraction...) avec son tarif en MAD. */
public class Acte {

    private long id;
    private String libelle;
    private BigDecimal prix = BigDecimal.ZERO;

    public Acte() {
    }

    public Acte(String libelle, BigDecimal prix) {
        this.libelle = libelle;
        this.prix = prix;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
