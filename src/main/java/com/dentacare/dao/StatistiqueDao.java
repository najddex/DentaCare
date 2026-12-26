package com.dentacare.dao;

import com.dentacare.model.StatutRdv;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Requêtes d'agrégation du module Statistiques (lecture seule). Période = [debut ; finExclue[. */
public interface StatistiqueDao {

    /** Nombre de rendez-vous par statut. */
    Map<StatutRdv, Long> compterRdvParStatut(LocalDate debut, LocalDate finExclue);

    /** Dates de création des patients de la période (le regroupement se fait dans le service). */
    List<LocalDate> datesCreationPatients(LocalDate debut, LocalDate finExclue);

    /** Date et montant de chaque paiement de la période. */
    Map<LocalDate, BigDecimal> encaissementsParJour(LocalDate debut, LocalDate finExclue);

    /** Actes facturés : libellé -> quantité totale (période = date de facture). */
    Map<String, Long> actesFacturesParLibelle(LocalDate debut, LocalDate finExclue);

    /** Somme des restes à payer de toutes les factures non soldées. */
    BigDecimal totalImpayes();
}
