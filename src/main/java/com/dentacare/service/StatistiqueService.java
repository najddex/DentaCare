package com.dentacare.service;

import com.dentacare.dao.StatistiqueDao;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.StatutRdv;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Module Statistiques (STA-1 à STA-5) : activité, taux, chiffre d'affaires, actes fréquents, export CSV. */
public class StatistiqueService {

    /** Résultat d'une analyse sur une période (bornes incluses). */
    public record Rapport(LocalDate debut, LocalDate fin,
                          Map<StatutRdv, Long> rdvParStatut, long totalRdv,
                          double tauxAnnulation, double tauxAbsence,
                          long nouveauxPatients, Map<YearMonth, Long> nouveauxPatientsParMois,
                          Map<YearMonth, BigDecimal> chiffreAffairesParMois, BigDecimal chiffreAffairesTotal,
                          BigDecimal totalImpayes, Map<String, Long> topActes) {
    }

    private final StatistiqueDao dao;
    private final Session session;
    private final Clock horloge;

    public StatistiqueService(StatistiqueDao dao, Session session) {
        this(dao, session, Clock.systemDefaultZone());
    }

    public StatistiqueService(StatistiqueDao dao, Session session, Clock horloge) {
        this.dao = dao;
        this.session = session;
        this.horloge = horloge;
    }

    /** Période par défaut : du 1er janvier de l'année en cours à aujourd'hui. */
    public LocalDate debutParDefaut() {
        return LocalDate.now(horloge).withDayOfYear(1);
    }

    public LocalDate finParDefaut() {
        return LocalDate.now(horloge);
    }

    public Rapport rapport(LocalDate debut, LocalDate fin) {
        session.exiger(Permission.CONSULTER_STATS);
        if (debut == null || fin == null) {
            throw new ValidationException("Choisissez la période (dates de début et de fin).");
        }
        if (fin.isBefore(debut)) {
            throw new ValidationException("La date de fin doit être après la date de début.");
        }
        LocalDate finExclue = fin.plusDays(1);

        Map<StatutRdv, Long> parStatut = dao.compterRdvParStatut(debut, finExclue);
        long total = parStatut.values().stream().mapToLong(Long::longValue).sum();
        double annul = taux(parStatut.getOrDefault(StatutRdv.ANNULE, 0L), total);
        double absent = taux(parStatut.getOrDefault(StatutRdv.ABSENT, 0L), total);

        Map<YearMonth, Long> patientsParMois = new TreeMap<>();
        long nouveaux = 0;
        for (LocalDate d : dao.datesCreationPatients(debut, finExclue)) {
            patientsParMois.merge(YearMonth.from(d), 1L, Long::sum);
            nouveaux++;
        }

        Map<YearMonth, BigDecimal> caParMois = new TreeMap<>();
        BigDecimal caTotal = BigDecimal.ZERO;
        for (Map.Entry<LocalDate, BigDecimal> e : dao.encaissementsParJour(debut, finExclue).entrySet()) {
            caParMois.merge(YearMonth.from(e.getKey()), e.getValue(), BigDecimal::add);
            caTotal = caTotal.add(e.getValue());
        }

        Map<String, Long> top = new LinkedHashMap<>();
        for (Map.Entry<String, Long> e : dao.actesFacturesParLibelle(debut, finExclue).entrySet()) {
            if (top.size() >= 5) {
                break;
            }
            top.put(e.getKey(), e.getValue());
        }
        return new Rapport(debut, fin, parStatut, total, annul, absent, nouveaux, patientsParMois,
                caParMois, caTotal, dao.totalImpayes(), top);
    }

    private static double taux(long n, long total) {
        return total == 0 ? 0 : 100.0 * n / total;
    }

    /** Export CSV du rapport (séparateur « ; » pour s'ouvrir directement dans Excel en français). */
    public String versCsv(Rapport r) {
        StringBuilder sb = new StringBuilder("﻿");
        sb.append("DentaCare - Statistiques;du ").append(r.debut()).append(" au ").append(r.fin()).append('\n');
        sb.append('\n').append("Rendez-vous par statut;Nombre\n");
        r.rdvParStatut().forEach((s, n) -> sb.append(s.getLibelle()).append(';').append(n).append('\n'));
        sb.append("Total;").append(r.totalRdv()).append('\n');
        sb.append(String.format(Locale.FRANCE, "Taux d'annulation (%%);%.1f%n", r.tauxAnnulation()));
        sb.append(String.format(Locale.FRANCE, "Taux d'absence (%%);%.1f%n", r.tauxAbsence()));
        sb.append('\n').append("Mois;Nouveaux patients\n");
        r.nouveauxPatientsParMois().forEach((m, n) -> sb.append(m).append(';').append(n).append('\n'));
        sb.append("Total;").append(r.nouveauxPatients()).append('\n');
        sb.append('\n').append("Mois;Chiffre d'affaires encaissé (MAD)\n");
        r.chiffreAffairesParMois().forEach((m, v) -> sb.append(m).append(';').append(montant(v)).append('\n'));
        sb.append("Total;").append(montant(r.chiffreAffairesTotal())).append('\n');
        sb.append("Total des impayés (MAD);").append(montant(r.totalImpayes())).append('\n');
        sb.append('\n').append("Acte;Quantité facturée\n");
        r.topActes().forEach((a, n) -> sb.append(a.replace(';', ',')).append(';').append(n).append('\n'));
        return sb.toString();
    }

    private static String montant(BigDecimal v) {
        return v.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }
}
