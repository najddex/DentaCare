package com.dentacare.service;

import com.dentacare.dao.StatistiqueDao;
import com.dentacare.exception.AccessDeniedException;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.Role;
import com.dentacare.model.StatutRdv;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Session;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatistiqueServiceTest {

    private static final StatistiqueDao DAO = new StatistiqueDao() {
        public Map<StatutRdv, Long> compterRdvParStatut(LocalDate d, LocalDate f) {
            Map<StatutRdv, Long> m = new EnumMap<>(StatutRdv.class);
            for (StatutRdv s : StatutRdv.values()) {
                m.put(s, 0L);
            }
            m.put(StatutRdv.TERMINE, 6L);
            m.put(StatutRdv.ANNULE, 2L);
            m.put(StatutRdv.ABSENT, 2L);
            return m;
        }

        public List<LocalDate> datesCreationPatients(LocalDate d, LocalDate f) {
            return List.of(LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 20), LocalDate.of(2026, 11, 2));
        }

        public Map<LocalDate, BigDecimal> encaissementsParJour(LocalDate d, LocalDate f) {
            Map<LocalDate, BigDecimal> m = new TreeMap<>();
            m.put(LocalDate.of(2026, 10, 3), new BigDecimal("400.00"));
            m.put(LocalDate.of(2026, 10, 9), new BigDecimal("100.50"));
            m.put(LocalDate.of(2026, 11, 2), new BigDecimal("700.00"));
            return m;
        }

        public Map<String, Long> actesFacturesParLibelle(LocalDate d, LocalDate f) {
            Map<String, Long> m = new LinkedHashMap<>();
            for (int i = 1; i <= 7; i++) {
                m.put("Acte " + i, (long) (10 - i));
            }
            return m;
        }

        public BigDecimal totalImpayes() {
            return new BigDecimal("1250.00");
        }
    };

    private Session session(Role role) {
        Session s = new Session();
        Utilisateur u = new Utilisateur();
        u.setRole(role);
        s.ouvrir(u);
        return s;
    }

    @Test
    void calculeTauxEtTotaux() {
        StatistiqueService svc = new StatistiqueService(DAO, session(Role.DENTISTE));
        StatistiqueService.Rapport r = svc.rapport(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31));
        assertEquals(10, r.totalRdv());
        assertEquals(20.0, r.tauxAnnulation(), 0.001);
        assertEquals(20.0, r.tauxAbsence(), 0.001);
        assertEquals(3, r.nouveauxPatients());
        assertEquals(2L, r.nouveauxPatientsParMois().get(YearMonth.of(2026, 10)));
        assertEquals(new BigDecimal("500.50"), r.chiffreAffairesParMois().get(YearMonth.of(2026, 10)));
        assertEquals(new BigDecimal("1200.50"), r.chiffreAffairesTotal());
        assertEquals(5, r.topActes().size());
        assertEquals(new BigDecimal("1250.00"), r.totalImpayes());
    }

    @Test
    void periodeInvalideEtDroits() {
        StatistiqueService svc = new StatistiqueService(DAO, session(Role.ADMIN));
        assertThrows(ValidationException.class, () -> svc.rapport(LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 1)));
        StatistiqueService secretaire = new StatistiqueService(DAO, session(Role.SECRETAIRE));
        assertThrows(AccessDeniedException.class, () -> secretaire.rapport(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1)));
    }

    @Test
    void exportCsv() {
        StatistiqueService svc = new StatistiqueService(DAO, session(Role.ADMIN));
        String csv = svc.versCsv(svc.rapport(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31)));
        assertTrue(csv.contains("Taux d'annulation (%);20,0"));
        assertTrue(csv.contains("2026-10;500,50"));
        assertTrue(csv.contains("Total des impayés (MAD);1250,00"));
    }
}
