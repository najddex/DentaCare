package com.dentacare.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Facture d'un patient. Le total, le montant payé et le reste à payer sont calculés
 * à partir des lignes et des paiements : ils ne sont pas stockés (RG6, RG7).
 */
public class Facture {

    private long id;
    private String numero;
    private Patient patient;
    private LocalDate date;
    private StatutFacture statut = StatutFacture.IMPAYEE;
    private final List<LigneFacture> lignes = new ArrayList<>();
    private final List<Paiement> paiements = new ArrayList<>();

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public Patient getPatient() {
        return patient;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public StatutFacture getStatut() {
        return statut;
    }

    public void setStatut(StatutFacture statut) {
        this.statut = statut;
    }

    public List<LigneFacture> getLignes() {
        return Collections.unmodifiableList(lignes);
    }

    public void ajouterLigne(LigneFacture ligne) {
        lignes.add(ligne);
    }

    public List<Paiement> getPaiements() {
        return Collections.unmodifiableList(paiements);
    }

    public void ajouterPaiement(Paiement paiement) {
        paiements.add(paiement);
    }

    /** Somme des montants de toutes les lignes. */
    public BigDecimal getTotal() {
        return lignes.stream().map(LigneFacture::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Somme de tous les paiements reçus. */
    public BigDecimal getTotalPaye() {
        return paiements.stream().map(Paiement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Reste à payer = total - montant payé. */
    public BigDecimal getReste() {
        return getTotal().subtract(getTotalPaye());
    }
}
