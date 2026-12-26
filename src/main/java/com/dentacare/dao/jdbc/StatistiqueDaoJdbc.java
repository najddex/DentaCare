package com.dentacare.dao.jdbc;

import com.dentacare.dao.StatistiqueDao;
import com.dentacare.model.StatutRdv;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Requêtes d'agrégation (SQL standard : GROUP BY / SUM / COUNT, aucune fonction propre à MySQL). */
public class StatistiqueDaoJdbc implements StatistiqueDao {

    @Override
    public Map<StatutRdv, Long> compterRdvParStatut(LocalDate debut, LocalDate finExclue) {
        Map<StatutRdv, Long> resultat = new EnumMap<>(StatutRdv.class);
        for (StatutRdv s : StatutRdv.values()) {
            resultat.put(s, 0L);
        }
        JdbcUtil.lister("SELECT statut, COUNT(*) AS n FROM rendez_vous WHERE date_heure >= ? AND date_heure < ? "
                        + "GROUP BY statut",
                rs -> resultat.put(StatutRdv.valueOf(rs.getString("statut")), rs.getLong("n")),
                debut.atStartOfDay(), finExclue.atStartOfDay());
        return resultat;
    }

    @Override
    public List<LocalDate> datesCreationPatients(LocalDate debut, LocalDate finExclue) {
        return JdbcUtil.lister("SELECT date_creation FROM patient WHERE date_creation >= ? AND date_creation < ?",
                rs -> {
                    Date d = rs.getDate("date_creation");
                    return d.toLocalDate();
                }, debut, finExclue);
    }

    @Override
    public Map<LocalDate, BigDecimal> encaissementsParJour(LocalDate debut, LocalDate finExclue) {
        Map<LocalDate, BigDecimal> resultat = new TreeMap<>();
        JdbcUtil.lister("SELECT `date` AS jour, SUM(montant) AS total FROM paiement WHERE `date` >= ? AND `date` < ? "
                        + "GROUP BY `date`",
                rs -> resultat.put(rs.getDate("jour").toLocalDate(), rs.getBigDecimal("total")), debut, finExclue);
        return resultat;
    }

    @Override
    public Map<String, Long> actesFacturesParLibelle(LocalDate debut, LocalDate finExclue) {
        Map<String, Long> resultat = new LinkedHashMap<>();
        JdbcUtil.lister("SELECT a.libelle AS libelle, SUM(l.quantite) AS n FROM ligne_facture l "
                        + "JOIN facture f ON f.id = l.facture_id JOIN acte a ON a.id = l.acte_id "
                        + "WHERE f.`date` >= ? AND f.`date` < ? GROUP BY a.libelle ORDER BY n DESC, a.libelle",
                rs -> resultat.put(rs.getString("libelle"), rs.getLong("n")), debut, finExclue);
        return resultat;
    }

    @Override
    public BigDecimal totalImpayes() {
        BigDecimal facture = somme("SELECT SUM(l.quantite * l.prix_unitaire) FROM ligne_facture l "
                + "JOIN facture f ON f.id = l.facture_id WHERE f.statut <> 'PAYEE'");
        BigDecimal paye = somme("SELECT SUM(p.montant) FROM paiement p "
                + "JOIN facture f ON f.id = p.facture_id WHERE f.statut <> 'PAYEE'");
        return facture.subtract(paye);
    }

    private static BigDecimal somme(String sql) {
        List<BigDecimal> l = JdbcUtil.lister(sql, rs -> rs.getBigDecimal(1));
        BigDecimal v = l.isEmpty() ? null : l.get(0);
        return v == null ? BigDecimal.ZERO : v;
    }
}
