package com.dentacare.dao;

import com.dentacare.model.ActeRealise;

import java.util.List;

public interface ActeRealiseDao extends GenericDao<ActeRealise, Long> {
    List<ActeRealise> findByPatient(long patientId);

    /** Actes réalisés d'un patient qui ne sont pas encore rattachés à une facture. */
    List<ActeRealise> findNonFactures(long patientId);

    List<ActeRealise> findByRdv(long rdvId);
}
