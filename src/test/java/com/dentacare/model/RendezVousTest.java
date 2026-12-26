package com.dentacare.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règle RG5 : pas de chevauchement de rendez-vous pour un même dentiste. */
class RendezVousTest {

    private static Utilisateur dentiste(long id) {
        Utilisateur u = new Utilisateur("d" + id, "h", "Dentiste " + id, Role.DENTISTE);
        u.setId(id);
        return u;
    }

    private static RendezVous rdv(long id, Utilisateur dentiste, int heure, int minute, int duree) {
        RendezVous r = new RendezVous();
        r.setId(id);
        r.setDentiste(dentiste);
        r.setDateHeure(LocalDateTime.of(2026, 11, 12, heure, minute));
        r.setDureeMinutes(duree);
        return r;
    }

    @Test
    void deuxPlagesQuiSeRecouvrentSeChevauchent() {
        Utilisateur d = dentiste(1);
        assertTrue(rdv(1, d, 9, 0, 60).chevauche(rdv(2, d, 9, 30, 30)));
        assertTrue(rdv(1, d, 9, 30, 30).chevauche(rdv(2, d, 9, 0, 60)));
    }

    @Test
    void desRendezVousConsecutifsNeSeChevauchentPas() {
        Utilisateur d = dentiste(1);
        assertFalse(rdv(1, d, 9, 0, 30).chevauche(rdv(2, d, 9, 30, 30)));
    }

    @Test
    void deuxDentistesDifferentsPeuventAvoirLeMemeCreneau() {
        assertFalse(rdv(1, dentiste(1), 9, 0, 60).chevauche(rdv(2, dentiste(2), 9, 0, 60)));
    }

    @Test
    void unRendezVousAnnuleLibereSonCreneau() {
        Utilisateur d = dentiste(1);
        RendezVous annule = rdv(1, d, 9, 0, 60);
        annule.setStatut(StatutRdv.ANNULE);
        assertFalse(annule.chevauche(rdv(2, d, 9, 0, 60)));
        assertFalse(rdv(2, d, 9, 0, 60).chevauche(annule));
    }

    @Test
    void unRendezVousNeSeChevauchePasLuiMeme() {
        Utilisateur d = dentiste(1);
        assertFalse(rdv(5, d, 9, 0, 60).chevauche(rdv(5, d, 9, 15, 30)));
    }
}
