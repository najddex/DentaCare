package com.dentacare.dao;

import com.dentacare.model.Paiement;

import java.util.List;

public interface PaiementDao extends GenericDao<Paiement, Long> {

    List<Paiement> findByFacture(long factureId);
}
