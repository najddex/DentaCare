package com.dentacare.dao;

import com.dentacare.model.Facture;

import java.util.List;

public interface FactureDao extends GenericDao<Facture, Long> {

    /** Factures impayées ou partiellement payées. */
    List<Facture> findImpayees();

    List<Facture> findByPatient(long patientId);
}
