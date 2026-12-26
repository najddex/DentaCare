package com.dentacare.dao.jdbc;

import com.dentacare.dao.PatientDao;
import com.dentacare.model.Patient;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC de {@link PatientDao}. Le numéro de dossier DOS-000001 est généré à l'insertion. */
public class PatientDaoJdbc implements PatientDao {

    private static final String SELECT = "SELECT " + RowMappers.PATIENT_COLS + " FROM patient p ";

    @Override
    public Patient save(Patient p) {
        return JdbcUtil.transaction(c -> {
            if (p.getDateCreation() == null) {
                p.setDateCreation(LocalDate.now());
            }
            // numéro provisoire unique, remplacé par DOS-%06d dès que l'id est connu
            String provisoire = "TMP-" + System.nanoTime();
            long id = JdbcUtil.inserer(c,
                    "INSERT INTO patient (numero_dossier, nom, prenom, date_naissance, telephone, email, adresse, "
                            + "antecedents, archive, date_creation) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    provisoire, p.getNom(), p.getPrenom(), p.getDateNaissance(), p.getTelephone(), p.getEmail(),
                    p.getAdresse(), p.getAntecedents(), p.isArchive(), p.getDateCreation());
            String numero = String.format("DOS-%06d", id);
            JdbcUtil.modifier(c, "UPDATE patient SET numero_dossier = ? WHERE id = ?", numero, id);
            p.setId(id);
            p.setNumeroDossier(numero);
            return p;
        });
    }

    @Override
    public Optional<Patient> findById(Long id) {
        return JdbcUtil.trouver(SELECT + "WHERE p.id = ?", RowMappers::patient, id);
    }

    @Override
    public List<Patient> findAll() {
        return JdbcUtil.lister(SELECT + "ORDER BY p.nom, p.prenom", RowMappers::patient);
    }

    @Override
    public List<Patient> rechercher(String texte) {
        return rechercher(texte, false);
    }

    @Override
    public List<Patient> rechercher(String texte, boolean inclureArchives) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (!inclureArchives) {
            sql.append("AND p.archive = FALSE ");
        }
        String t = texte == null ? "" : texte.trim();
        if (!t.isEmpty()) {
            sql.append("AND (LOWER(p.nom) LIKE ? OR LOWER(p.prenom) LIKE ? OR LOWER(CONCAT(p.prenom, ' ', p.nom)) LIKE ? "
                    + "OR LOWER(CONCAT(p.nom, ' ', p.prenom)) LIKE ? OR p.telephone LIKE ? "
                    + "OR LOWER(p.numero_dossier) LIKE ?) ");
            String motif = "%" + t.toLowerCase().replace("%", "").replace("_", "") + "%";
            for (int i = 0; i < 6; i++) {
                params.add(motif);
            }
        }
        sql.append("ORDER BY p.nom, p.prenom");
        return JdbcUtil.lister(sql.toString(), RowMappers::patient, params.toArray());
    }

    @Override
    public void update(Patient p) {
        JdbcUtil.modifier("UPDATE patient SET nom = ?, prenom = ?, date_naissance = ?, telephone = ?, email = ?, "
                        + "adresse = ?, antecedents = ?, archive = ? WHERE id = ?",
                p.getNom(), p.getPrenom(), p.getDateNaissance(), p.getTelephone(), p.getEmail(), p.getAdresse(),
                p.getAntecedents(), p.isArchive(), p.getId());
    }

    /** Un patient n'est jamais supprimé (RG3) : utiliser l'archivage. */
    @Override
    public void delete(Long id) {
        JdbcUtil.modifier("UPDATE patient SET archive = TRUE WHERE id = ?", id);
    }
}
