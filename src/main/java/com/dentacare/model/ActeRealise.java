package com.dentacare.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Acte réalisé par un dentiste sur un patient (FIN-2). Le prix est copié du catalogue au moment
 * de la saisie (RG6). Tant que {@code factureId == 0}, l'acte n'a pas encore été facturé.
 */
public class ActeRealise {
    private long id;
    private Patient patient;
    private Acte acte;
    private Utilisateur dentiste;
    private long rdvId;
    private LocalDate date;
    private int quantite = 1;
    private BigDecimal prixUnitaire = BigDecimal.ZERO;
    private long factureId;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }
    public Acte getActe() { return acte; }
    public void setActe(Acte acte) { this.acte = acte; }
    public Utilisateur getDentiste() { return dentiste; }
    public void setDentiste(Utilisateur dentiste) { this.dentiste = dentiste; }
    /** Rendez-vous associé, 0 si l'acte n'est lié à aucun rendez-vous. */
    public long getRdvId() { return rdvId; }
    public void setRdvId(long rdvId) { this.rdvId = rdvId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }
    public long getFactureId() { return factureId; }
    public void setFactureId(long factureId) { this.factureId = factureId; }

    public boolean isFacture() { return factureId != 0; }

    public BigDecimal getMontant() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }
}
