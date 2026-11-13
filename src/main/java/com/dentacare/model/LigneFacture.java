package com.dentacare.model;

import java.math.BigDecimal;

/** Ligne d'une facture. Le prix unitaire est figé au moment de la facturation (RG6). */
public class LigneFacture {

    private long id;
    private Acte acte;
    private int quantite = 1;
    private BigDecimal prixUnitaire = BigDecimal.ZERO;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Acte getActe() {
        return acte;
    }

    public void setActe(Acte acte) {
        this.acte = acte;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }

    /** Montant de la ligne = quantité x prix unitaire. */
    public BigDecimal getMontant() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }
}
