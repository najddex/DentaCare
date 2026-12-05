package com.dentacare.dao.jdbc;

import com.dentacare.dao.RendezVousDao;
import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutRdv;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC de {@link RendezVousDao}. */
public class RendezVousDaoJdbc implements RendezVousDao {

    private static final String SELECT = "SELECT " + RowMappers.RDV_COLS + ", " + RowMappers.PATIENT_COLS + ", "
            + RowMappers.DENTISTE_COLS + " FROM rendez_vous r "
            + "JOIN patient p ON p.id = r.patient_id JOIN utilisateur u ON u.id = r.dentiste_id ";

    @Override
    public RendezVous save(RendezVous r) {
        return JdbcUtil.transaction(c -> {
            r.setId(JdbcUtil.inserer(c, "INSERT INTO rendez_vous (patient_id, dentiste_id, date_heure, duree_minutes, "
                            + "motif, statut) VALUES (?, ?, ?, ?, ?, ?)",
                    r.getPatient().getId(), r.getDentiste().getId(), r.getDateHeure(), r.getDureeMinutes(),
                    r.getMotif(), r.getStatut().name()));
            return r;
        });
    }

    @Override
    public Optional<RendezVous> findById(Long id) {
        return JdbcUtil.trouver(SELECT + "WHERE r.id = ?", RowMappers::rendezVous, id);
    }

    @Override
    public List<RendezVous> findAll() {
        return JdbcUtil.lister(SELECT + "ORDER BY r.date_heure", RowMappers::rendezVous);
    }

    @Override
    public List<RendezVous> findByDate(LocalDate date) {
        return findEntre(date, date.plusDays(1));
    }

    @Override
    public List<RendezVous> findEntre(LocalDate debut, LocalDate finExclue) {
        return JdbcUtil.lister(SELECT + "WHERE r.date_heure >= ? AND r.date_heure < ? ORDER BY r.date_heure, u.nom_complet",
                RowMappers::rendezVous, debut.atStartOfDay(), finExclue.atStartOfDay());
    }

    @Override
    public List<RendezVous> findByPatient(long patientId) {
        return JdbcUtil.lister(SELECT + "WHERE r.patient_id = ? ORDER BY r.date_heure DESC",
                RowMappers::rendezVous, patientId);
    }

    /**
     * Conflit (RG5) : le contrôle est fait en Java sur les rendez-vous non annulés du même dentiste
     * le même jour (et la veille, pour un rendez-vous qui déborderait), ce qui évite les fonctions
     * de date propres à un SGBD.
     */
    @Override
    public boolean existeConflit(RendezVous rdv) {
        LocalDate jour = rdv.getDateHeure().toLocalDate();
        List<RendezVous> memeJour = JdbcUtil.lister(
                SELECT + "WHERE r.dentiste_id = ? AND r.statut <> ? AND r.date_heure >= ? AND r.date_heure < ?",
                RowMappers::rendezVous, rdv.getDentiste().getId(), StatutRdv.ANNULE.name(),
                jour.minusDays(1).atStartOfDay(), jour.plusDays(1).atStartOfDay());
        return memeJour.stream().anyMatch(rdv::chevauche);
    }

    @Override
    public void update(RendezVous r) {
        JdbcUtil.modifier("UPDATE rendez_vous SET patient_id = ?, dentiste_id = ?, date_heure = ?, duree_minutes = ?, "
                        + "motif = ?, statut = ? WHERE id = ?",
                r.getPatient().getId(), r.getDentiste().getId(), r.getDateHeure(), r.getDureeMinutes(),
                r.getMotif(), r.getStatut().name(), r.getId());
    }

    @Override
    public void delete(Long id) {
        JdbcUtil.modifier("DELETE FROM rendez_vous WHERE id = ?", id);
    }
}
