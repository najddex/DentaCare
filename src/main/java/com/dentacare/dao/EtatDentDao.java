package com.dentacare.dao;

import com.dentacare.model.EtatDent;

import java.util.List;

/** Accès à la table etat_dent (odontogramme). */
public interface EtatDentDao {
    List<EtatDent> findByPatient(long patientId);

    /** Crée ou remplace la fiche d'une dent. */
    void enregistrer(long patientId, EtatDent dent, long dentisteId);

    /** Passe toutes les dents d'un patient d'un état à un autre ; retourne le nombre de dents modifiées. */
    int changerEtat(long patientId, String ancien, String nouveau);
}
