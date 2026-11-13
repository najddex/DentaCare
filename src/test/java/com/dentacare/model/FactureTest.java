package com.dentacare.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Règles RG6 et RG7 : total, montant payé et reste à payer sont calculés, jamais stockés. */
class FactureTest {

    private static LigneFacture ligne(String prix, int quantite) {
        LigneFacture l = new LigneFacture();
        l.setPrixUnitaire(new BigDecimal(prix));
        l.setQuantite(quantite);
        return l;
    }

    private static Paiement paiement(String montant) {
        Paiement p = new Paiement();
        p.setMontant(new BigDecimal(montant));
        p.setDate(LocalDate.of(2026, 11, 12));
        p.setMode(ModePaiement.ESPECES);
        return p;
    }

    @Test
    void leTotalEstLaSommeDesLignes() {
        Facture f = new Facture();
        f.ajouterLigne(ligne("400.00", 1));   // détartrage
        f.ajouterLigne(ligne("300.00", 2));   // 2 extractions
        assertEquals(new BigDecimal("1000.00"), f.getTotal());
    }

    @Test
    void leResteEstLeTotalMoinsLesPaiements() {
        Facture f = new Facture();
        f.ajouterLigne(ligne("2500.00", 1));
        f.ajouterPaiement(paiement("1000.00"));
        f.ajouterPaiement(paiement("500.00"));
        assertEquals(new BigDecimal("1500.00"), f.getTotalPaye());
        assertEquals(new BigDecimal("1000.00"), f.getReste());
    }

    @Test
    void uneFactureVideAUnTotalNul() {
        assertEquals(BigDecimal.ZERO, new Facture().getTotal());
    }
}
