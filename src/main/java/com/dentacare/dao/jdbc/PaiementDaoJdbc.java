package com.dentacare.dao.jdbc;

import com.dentacare.dao.PaiementDao;
import com.dentacare.model.Paiement;
import com.dentacare.model.StatutFacture;

import java.util.List;
import java.util.Optional;

/** Implémentation JDBC des paiements. */
public class PaiementDaoJdbc implements PaiementDao {

    private static final String SELECT = "SELECT id, facture_id, `date`, montant, mode FROM paiement ";

    @Override
    public Paiement save(Paiement p) {
        return JdbcUtil.transaction(c -> {
            p.setId(inserer(c, p));
            return p;
        });
    }

    @Override
    public Paiement enregistrer(Paiement p, StatutFacture nouveauStatut) {
        return JdbcUtil.transaction(c -> {
            p.setId(inserer(c, p));
            JdbcUtil.modifier(c, "UPDATE facture SET statut = ? WHERE id = ?", nouveauStatut.name(), p.getFactureId());
            return p;
        });
    }

    private static long inserer(java.sql.Connection c, Paiement p) throws java.sql.SQLException {
        return JdbcUtil.inserer(c, "INSERT INTO paiement (facture_id, `date`, montant, mode) VALUES (?, ?, ?, ?)",
                p.getFactureId(), p.getDate(), p.getMontant(), p.getMode().name());
    }

    @Override
    public Optional<Paiement> findById(Long id) {
        return JdbcUtil.trouver(SELECT + "WHERE id = ?", RowMappers::paiement, id);
    }

    @Override
    public List<Paiement> findAll() {
        return JdbcUtil.lister(SELECT + "ORDER BY `date`, id", RowMappers::paiement);
    }

    @Override
    public List<Paiement> findByFacture(long factureId) {
        return JdbcUtil.lister(SELECT + "WHERE facture_id = ? ORDER BY `date`, id", RowMappers::paiement, factureId);
    }

    @Override
    public void update(Paiement p) {
        JdbcUtil.modifier("UPDATE paiement SET `date` = ?, montant = ?, mode = ? WHERE id = ?",
                p.getDate(), p.getMontant(), p.getMode().name(), p.getId());
    }

    @Override
    public void delete(Long id) {
        JdbcUtil.modifier("DELETE FROM paiement WHERE id = ?", id);
    }
}
