package com.dentacare.dao;

import com.dentacare.model.Facture;
import com.dentacare.model.StatutFacture;

import java.util.List;

public interface FactureDao extends GenericDao<Facture, Long> {
    /** Factures impayées ou partiellement payées (avec lignes et paiements). */
    List<Facture> findImpayees();

    List<Facture> findByPatient(long patientId);

    /**
     * Enregistre la facture, ses lignes et le rattachement des actes réalisés de façon atomique
     * (une seule transaction). Le numéro (FAC-000001...) est généré.
     */
    Facture creer(Facture facture, List<Long> actesRealisesIds);

    void updateStatut(long factureId, StatutFacture statut);
}
