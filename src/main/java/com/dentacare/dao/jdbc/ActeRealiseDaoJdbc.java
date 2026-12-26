package com.dentacare.dao.jdbc;

import com.dentacare.dao.ActeRealiseDao;
import com.dentacare.model.ActeRealise;

import java.util.List;
import java.util.Optional;

/** Implémentation JDBC des actes réalisés (FIN-2). */
public class ActeRealiseDaoJdbc implements ActeRealiseDao {

    private static final String SELECT = "SELECT " + RowMappers.ACTE_REALISE_COLS + ", " + RowMappers.PATIENT_COLS
            + ", " + RowMappers.DENTISTE_COLS + ", " + RowMappers.ACTE_COLS + " FROM acte_realise ar "
            + "JOIN patient p ON p.id = ar.patient_id JOIN utilisateur u ON u.id = ar.dentiste_id "
            + "JOIN acte a ON a.id = ar.acte_id ";

    @Override
    public ActeRealise save(ActeRealise ar) {
        return JdbcUtil.transaction(c -> {
            ar.setId(JdbcUtil.inserer(c, "INSERT INTO acte_realise (patient_id, acte_id, dentiste_id, rdv_id, `date`, "
                            + "quantite, prix_unitaire) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    ar.getPatient().getId(), ar.getActe().getId(), ar.getDentiste().getId(),
                    ar.getRdvId() == 0 ? null : ar.getRdvId(), ar.getDate(), ar.getQuantite(), ar.getPrixUnitaire()));
            return ar;
        });
    }

    @Override
    public Optional<ActeRealise> findById(Long id) {
        return JdbcUtil.trouver(SELECT + "WHERE ar.id = ?", RowMappers::acteRealise, id);
    }

    @Override
    public List<ActeRealise> findAll() {
        return JdbcUtil.lister(SELECT + "ORDER BY ar.`date` DESC, ar.id DESC", RowMappers::acteRealise);
    }

    @Override
    public List<ActeRealise> findByPatient(long patientId) {
        return JdbcUtil.lister(SELECT + "WHERE ar.patient_id = ? ORDER BY ar.`date` DESC, ar.id DESC",
                RowMappers::acteRealise, patientId);
    }

    @Override
    public List<ActeRealise> findNonFactures(long patientId) {
        return JdbcUtil.lister(SELECT + "WHERE ar.patient_id = ? AND ar.facture_id IS NULL ORDER BY ar.`date`, ar.id",
                RowMappers::acteRealise, patientId);
    }

    @Override
    public List<ActeRealise> findByRdv(long rdvId) {
        return JdbcUtil.lister(SELECT + "WHERE ar.rdv_id = ? ORDER BY ar.id", RowMappers::acteRealise, rdvId);
    }

    @Override
    public void update(ActeRealise ar) {
        JdbcUtil.modifier("UPDATE acte_realise SET acte_id = ?, quantite = ?, prix_unitaire = ?, `date` = ? WHERE id = ? "
                        + "AND facture_id IS NULL",
                ar.getActe().getId(), ar.getQuantite(), ar.getPrixUnitaire(), ar.getDate(), ar.getId());
    }

    /** Seul un acte non encore facturé peut être supprimé. */
    @Override
    public void delete(Long id) {
        JdbcUtil.modifier("DELETE FROM acte_realise WHERE id = ? AND facture_id IS NULL", id);
    }
}
