package com.dentacare.dao.jdbc;

import com.dentacare.dao.FactureDao;
import com.dentacare.model.Facture;
import com.dentacare.model.LigneFacture;
import com.dentacare.model.Paiement;
import com.dentacare.model.StatutFacture;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation JDBC de {@link FactureDao}. La création d'une facture (en-tête, lignes, génération
 * du numéro, rattachement des actes réalisés) est une transaction unique : tout ou rien.
 */
public class FactureDaoJdbc implements FactureDao {

    private static final String SELECT = "SELECT " + RowMappers.FACTURE_COLS + ", " + RowMappers.PATIENT_COLS
            + " FROM facture f JOIN patient p ON p.id = f.patient_id ";

    @Override
    public Facture save(Facture f) {
        return creer(f, List.of());
    }

    @Override
    public Facture creer(Facture f, List<Long> actesRealisesIds) {
        return JdbcUtil.transaction(c -> {
            long id = JdbcUtil.inserer(c, "INSERT INTO facture (numero, patient_id, `date`, statut) VALUES (?, ?, ?, ?)",
                    "TMP-" + System.nanoTime(), f.getPatient().getId(), f.getDate(), f.getStatut().name());
            String numero = String.format("FAC-%06d", id);
            JdbcUtil.modifier(c, "UPDATE facture SET numero = ? WHERE id = ?", numero, id);
            f.setId(id);
            f.setNumero(numero);
            for (LigneFacture l : f.getLignes()) {
                l.setId(JdbcUtil.inserer(c, "INSERT INTO ligne_facture (facture_id, acte_id, quantite, prix_unitaire) "
                        + "VALUES (?, ?, ?, ?)", id, l.getActe().getId(), l.getQuantite(), l.getPrixUnitaire()));
            }
            for (Long arId : actesRealisesIds) {
                JdbcUtil.modifier(c, "UPDATE acte_realise SET facture_id = ? WHERE id = ? AND facture_id IS NULL",
                        id, arId);
            }
            return f;
        });
    }

    @Override
    public Optional<Facture> findById(Long id) {
        try (Connection c = JdbcUtil.connexion()) {
            List<Facture> l = JdbcUtil.lister(c, SELECT + "WHERE f.id = ?", RowMappers::facture, id);
            if (l.isEmpty()) {
                return Optional.empty();
            }
            charger(c, l.get(0));
            return Optional.of(l.get(0));
        } catch (SQLException e) {
            throw JdbcUtil.erreur("la lecture de la facture", e);
        }
    }

    @Override
    public List<Facture> findAll() {
        return lire(SELECT + "ORDER BY f.id DESC");
    }

    @Override
    public List<Facture> findImpayees() {
        return lire(SELECT + "WHERE f.statut <> ? ORDER BY f.`date`, f.id", StatutFacture.PAYEE.name());
    }

    @Override
    public List<Facture> findByPatient(long patientId) {
        return lire(SELECT + "WHERE f.patient_id = ? ORDER BY f.id DESC", patientId);
    }

    private List<Facture> lire(String sql, Object... params) {
        try (Connection c = JdbcUtil.connexion()) {
            List<Facture> factures = JdbcUtil.lister(c, sql, RowMappers::facture, params);
            for (Facture f : factures) {
                charger(c, f);
            }
            return factures;
        } catch (SQLException e) {
            throw JdbcUtil.erreur("la lecture des factures", e);
        }
    }

    /** Charge les lignes et les paiements de la facture. */
    private static void charger(Connection c, Facture f) throws SQLException {
        List<LigneFacture> lignes = JdbcUtil.lister(c, "SELECT l.id AS l_id, l.quantite AS l_quantite, "
                + "l.prix_unitaire AS l_prix, " + RowMappers.ACTE_COLS + " FROM ligne_facture l "
                + "JOIN acte a ON a.id = l.acte_id WHERE l.facture_id = ? ORDER BY l.id", RowMappers::ligneFacture, f.getId());
        lignes.forEach(f::ajouterLigne);
        List<Paiement> paiements = JdbcUtil.lister(c, "SELECT id, facture_id, `date`, montant, mode FROM paiement "
                + "WHERE facture_id = ? ORDER BY `date`, id", RowMappers::paiement, f.getId());
        paiements.forEach(f::ajouterPaiement);
    }

    @Override
    public void updateStatut(long factureId, StatutFacture statut) {
        JdbcUtil.modifier("UPDATE facture SET statut = ? WHERE id = ?", statut.name(), factureId);
    }

    @Override
    public void update(Facture f) {
        updateStatut(f.getId(), f.getStatut());
    }

    /** Supprime la facture et ses lignes ; les actes réalisés redeviennent « à facturer ». */
    @Override
    public void delete(Long id) {
        JdbcUtil.transaction(c -> {
            JdbcUtil.modifier(c, "UPDATE acte_realise SET facture_id = NULL WHERE facture_id = ?", id);
            JdbcUtil.modifier(c, "DELETE FROM ligne_facture WHERE facture_id = ?", id);
            JdbcUtil.modifier(c, "DELETE FROM facture WHERE id = ?", id);
            return Boolean.TRUE;
        });
    }
}
