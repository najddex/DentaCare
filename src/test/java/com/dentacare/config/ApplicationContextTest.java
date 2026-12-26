package com.dentacare.config;

import com.dentacare.dao.PatientDao;
import com.dentacare.dao.RendezVousDao;
import com.dentacare.security.Session;
import com.dentacare.service.AgendaService;
import com.dentacare.service.AuthService;
import com.dentacare.service.FinanceService;
import com.dentacare.service.OdontogrammeService;
import com.dentacare.service.PatientService;
import com.dentacare.service.StatistiqueService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Vérifie l'IoC par reflection : les composants déclarés dans application.properties sont créés et câblés. */
class ApplicationContextTest {

    @Test
    void creeEtCableTousLesComposants() {
        ApplicationContext ctx = ApplicationContext.getInstance();
        assertNotNull(ctx.getBean(AuthService.class));
        assertNotNull(ctx.getBean(PatientService.class));
        assertNotNull(ctx.getBean(AgendaService.class));
        assertNotNull(ctx.getBean(FinanceService.class));
        assertNotNull(ctx.getBean(StatistiqueService.class));
        assertNotNull(ctx.getBean(OdontogrammeService.class));
        assertNotNull(ctx.getBean(PatientDao.class)); // retrouvé par son interface
        assertNotNull(ctx.getBean(RendezVousDao.class));
    }

    @Test
    void sessionUniquePartagee() {
        ApplicationContext ctx = ApplicationContext.getInstance();
        assertSame(ctx.getBean(Session.class), ctx.getBean(Session.class));
    }

    @Test
    void composantInconnuLeveUneErreur() {
        assertThrows(IllegalStateException.class, () -> ApplicationContext.getInstance().getBean(Runnable.class));
    }
}
