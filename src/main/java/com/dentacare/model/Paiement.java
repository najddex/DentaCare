package com.dentacare.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Règlement (total ou partiel) d'une facture. */
public class Paiement {

    private long id;
    private long factureId;
    private LocalDate date;
    private BigDecimal montant = BigDecimal.ZERO;
    private ModePaiement mode;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getFactureId() {
        return factureId;
    }

    public void setFactureId(long factureId) {
        this.factureId = factureId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public ModePaiement getMode() {
        return mode;
    }

    public void setMode(ModePaiement mode) {
        this.mode = mode;
    }
}
