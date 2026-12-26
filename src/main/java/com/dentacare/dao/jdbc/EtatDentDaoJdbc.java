package com.dentacare.dao.jdbc;

import com.dentacare.dao.EtatDentDao;
import com.dentacare.model.EtatDent;

import java.sql.Timestamp;
import java.util.List;

/** Implémentation JDBC de {@link EtatDentDao}. */
public class EtatDentDaoJdbc implements EtatDentDao {

    @Override
    public List<EtatDent> findByPatient(long patientId) {
        return JdbcUtil.lister("SELECT e.dent, e.etat, e.note, e.poche, e.traitement, u.nom_complet, e.maj "
                + "FROM etat_dent e LEFT JOIN utilisateur u ON u.id = e.dentiste_id "
                + "WHERE e.patient_id = ? ORDER BY e.dent", rs -> {
            Timestamp maj = rs.getTimestamp("maj");
            return new EtatDent(rs.getInt("dent"), rs.getString("etat"), rs.getString("note"), rs.getInt("poche"),
                    rs.getString("traitement"), rs.getString("nom_complet"),
                    maj == null ? null : maj.toLocalDateTime());
        }, patientId);
    }

    @Override
    public void enregistrer(long patientId, EtatDent d, long dentisteId) {
        JdbcUtil.modifier("INSERT INTO etat_dent (patient_id, dent, etat, note, poche, traitement, dentiste_id, maj) "
                        + "VALUES (?,?,?,?,?,?,?,NOW()) ON DUPLICATE KEY UPDATE etat = VALUES(etat), "
                        + "note = VALUES(note), poche = VALUES(poche), traitement = VALUES(traitement), "
                        + "dentiste_id = VALUES(dentiste_id), maj = NOW()",
                patientId, d.dent(), d.etat(), d.note(), d.poche(), d.traitement(), dentisteId);
    }

    @Override
    public int changerEtat(long patientId, String ancien, String nouveau) {
        return JdbcUtil.modifier("UPDATE etat_dent SET etat = ? WHERE patient_id = ? AND etat = ?",
                nouveau, patientId, ancien);
    }
}
