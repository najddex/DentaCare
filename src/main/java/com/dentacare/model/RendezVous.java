package com.dentacare.model;

import java.time.LocalDateTime;

/** Rendez-vous d'un patient avec un dentiste. */
public class RendezVous {

    private long id;
    private Patient patient;
    private Utilisateur dentiste;
    private LocalDateTime dateHeure;
    private int dureeMinutes;
    private String motif;
    private StatutRdv statut = StatutRdv.PLANIFIE;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Patient getPatient() {
        return patient;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public Utilisateur getDentiste() {
        return dentiste;
    }

    public void setDentiste(Utilisateur dentiste) {
        this.dentiste = dentiste;
    }

    public LocalDateTime getDateHeure() {
        return dateHeure;
    }

    public void setDateHeure(LocalDateTime dateHeure) {
        this.dateHeure = dateHeure;
    }

    public int getDureeMinutes() {
        return dureeMinutes;
    }

    public void setDureeMinutes(int dureeMinutes) {
        this.dureeMinutes = dureeMinutes;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public StatutRdv getStatut() {
        return statut;
    }

    public void setStatut(StatutRdv statut) {
        this.statut = statut;
    }

    /** Heure de fin du rendez-vous. */
    public LocalDateTime getFin() {
        return dateHeure.plusMinutes(dureeMinutes);
    }

    /**
     * Deux rendez-vous se chevauchent s'ils concernent le même dentiste et que leurs plages
     * horaires se recouvrent (RG5). Un rendez-vous annulé libère son créneau ; deux rendez-vous
     * consécutifs (fin = début) ne se chevauchent pas.
     */
    public boolean chevauche(RendezVous autre) {
        if (autre == null || statut == StatutRdv.ANNULE || autre.statut == StatutRdv.ANNULE) {
            return false;
        }
        if (dentiste == null || autre.dentiste == null || dentiste.getId() != autre.dentiste.getId()) {
            return false;
        }
        if (id != 0 && id == autre.id) {
            return false; // c'est le même rendez-vous
        }
        return dateHeure.isBefore(autre.getFin()) && autre.dateHeure.isBefore(getFin());
    }
}
