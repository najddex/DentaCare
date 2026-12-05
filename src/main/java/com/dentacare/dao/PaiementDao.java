package com.dentacare.dao;

import com.dentacare.model.Paiement;
import com.dentacare.model.StatutFacture;

import java.util.List;

public interface PaiementDao extends GenericDao<Paiement, Long> {
    List<Paiement> findByFacture(long factureId);

    /** Enregistre le paiement ET met à jour le statut de la facture dans la même transaction (RG8). */
    Paiement enregistrer(Paiement paiement, StatutFacture nouveauStatut);
}
