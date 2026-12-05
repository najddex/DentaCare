package com.dentacare.dao.jdbc;

import com.dentacare.model.Acte;
import com.dentacare.model.ActeRealise;
import com.dentacare.model.Facture;
import com.dentacare.model.LigneFacture;
import com.dentacare.model.ModePaiement;
import com.dentacare.model.Paiement;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.Role;
import com.dentacare.model.StatutFacture;
import com.dentacare.model.StatutRdv;
import com.dentacare.model.Utilisateur;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;

/**
 * Mappers ResultSet -> objets métier (ORM manuel, comme dans le cours). Les requêtes qui joignent
 * plusieurs tables utilisent des alias de colonnes : p_ (patient), u_ (dentiste), a_ (acte).
 */
public final class RowMappers {

    private RowMappers() {
    }

    // ------------------------------------------------------------------ colonnes à sélectionner

    public static final String PATIENT_COLS =
            "p.id AS p_id, p.numero_dossier AS p_numero, p.nom AS p_nom, p.prenom AS p_prenom, "
                    + "p.date_naissance AS p_naissance, p.telephone AS p_tel, p.email AS p_email, "
                    + "p.adresse AS p_adresse, p.antecedents AS p_antecedents, p.archive AS p_archive, "
                    + "p.date_creation AS p_creation";

    public static final String DENTISTE_COLS =
            "u.id AS u_id, u.login AS u_login, u.password_hash AS u_hash, u.nom_complet AS u_nom, "
                    + "u.role AS u_role, u.actif AS u_actif";

    public static final String ACTE_COLS = "a.id AS a_id, a.libelle AS a_libelle, a.prix AS a_prix";

    // ------------------------------------------------------------------ mappers

    public static Patient patient(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.setId(rs.getLong("p_id"));
        p.setNumeroDossier(rs.getString("p_numero"));
        p.setNom(rs.getString("p_nom"));
        p.setPrenom(rs.getString("p_prenom"));
        p.setDateNaissance(date(rs, "p_naissance"));
        p.setTelephone(rs.getString("p_tel"));
        p.setEmail(rs.getString("p_email"));
        p.setAdresse(rs.getString("p_adresse"));
        p.setAntecedents(rs.getString("p_antecedents"));
        p.setArchive(rs.getBoolean("p_archive"));
        LocalDate creation = date(rs, "p_creation");
        p.setDateCreation(creation != null ? creation : LocalDate.now());
        return p;
    }

    public static Utilisateur dentiste(ResultSet rs) throws SQLException {
        Utilisateur u = new Utilisateur();
        u.setId(rs.getLong("u_id"));
        u.setLogin(rs.getString("u_login"));
        u.setPasswordHash(rs.getString("u_hash"));
        u.setNomComplet(rs.getString("u_nom"));
        u.setRole(Role.valueOf(rs.getString("u_role")));
        u.setActif(rs.getBoolean("u_actif"));
        return u;
    }

    public static Acte acte(ResultSet rs) throws SQLException {
        Acte a = new Acte();
        a.setId(rs.getLong("a_id"));
        a.setLibelle(rs.getString("a_libelle"));
        a.setPrix(rs.getBigDecimal("a_prix"));
        return a;
    }

    /** Requiert PATIENT_COLS, DENTISTE_COLS et les colonnes r.* de rendez_vous. */
    public static RendezVous rendezVous(ResultSet rs) throws SQLException {
        RendezVous r = new RendezVous();
        r.setId(rs.getLong("r_id"));
        r.setPatient(patient(rs));
        r.setDentiste(dentiste(rs));
        Timestamp t = rs.getTimestamp("r_date_heure");
        r.setDateHeure(t.toLocalDateTime());
        r.setDureeMinutes(rs.getInt("r_duree"));
        r.setMotif(rs.getString("r_motif"));
        r.setStatut(StatutRdv.valueOf(rs.getString("r_statut")));
        return r;
    }

    public static final String RDV_COLS =
            "r.id AS r_id, r.date_heure AS r_date_heure, r.duree_minutes AS r_duree, "
                    + "r.motif AS r_motif, r.statut AS r_statut";

    public static Paiement paiement(ResultSet rs) throws SQLException {
        Paiement p = new Paiement();
        p.setId(rs.getLong("id"));
        p.setFactureId(rs.getLong("facture_id"));
        p.setDate(date(rs, "date"));
        p.setMontant(rs.getBigDecimal("montant"));
        p.setMode(ModePaiement.valueOf(rs.getString("mode")));
        return p;
    }

    /** Requiert ACTE_COLS et les colonnes l.id, l.quantite, l.prix_unitaire. */
    public static LigneFacture ligneFacture(ResultSet rs) throws SQLException {
        LigneFacture l = new LigneFacture();
        l.setId(rs.getLong("l_id"));
        l.setActe(acte(rs));
        l.setQuantite(rs.getInt("l_quantite"));
        l.setPrixUnitaire(rs.getBigDecimal("l_prix"));
        return l;
    }

    /** Requiert PATIENT_COLS et f.id, f.numero, f.date, f.statut (lignes et paiements à charger ensuite). */
    public static Facture facture(ResultSet rs) throws SQLException {
        Facture f = new Facture();
        f.setId(rs.getLong("f_id"));
        f.setNumero(rs.getString("f_numero"));
        f.setPatient(patient(rs));
        f.setDate(date(rs, "f_date"));
        f.setStatut(StatutFacture.valueOf(rs.getString("f_statut")));
        return f;
    }

    public static final String FACTURE_COLS =
            "f.id AS f_id, f.numero AS f_numero, f.`date` AS f_date, f.statut AS f_statut";

    /** Requiert PATIENT_COLS, DENTISTE_COLS, ACTE_COLS et les colonnes ar.* d'acte_realise. */
    public static ActeRealise acteRealise(ResultSet rs) throws SQLException {
        ActeRealise ar = new ActeRealise();
        ar.setId(rs.getLong("ar_id"));
        ar.setPatient(patient(rs));
        ar.setDentiste(dentiste(rs));
        ar.setActe(acte(rs));
        ar.setRdvId(rs.getLong("ar_rdv"));
        ar.setDate(date(rs, "ar_date"));
        ar.setQuantite(rs.getInt("ar_quantite"));
        ar.setPrixUnitaire(rs.getBigDecimal("ar_prix"));
        ar.setFactureId(rs.getLong("ar_facture"));
        return ar;
    }

    public static final String ACTE_REALISE_COLS =
            "ar.id AS ar_id, ar.rdv_id AS ar_rdv, ar.`date` AS ar_date, ar.quantite AS ar_quantite, "
                    + "ar.prix_unitaire AS ar_prix, ar.facture_id AS ar_facture";

    // ------------------------------------------------------------------ outils

    private static LocalDate date(ResultSet rs, String colonne) throws SQLException {
        Date d = rs.getDate(colonne);
        return d == null ? null : d.toLocalDate();
    }
}
