package com.dentacare;

import com.dentacare.config.ApplicationContext;
import com.dentacare.security.Session;
import com.dentacare.service.AgendaService;
import com.dentacare.service.AuthService;
import com.dentacare.service.FinanceService;
import com.dentacare.service.OdontogrammeService;
import com.dentacare.service.PatientService;
import com.dentacare.service.StatistiqueService;

/**
 * Façade de l'interface vers les composants de l'application. Les DAO et les services ne sont plus
 * créés ici avec {@code new} : ils sont instanciés par reflection par {@link ApplicationContext}
 * à partir de application.properties (inversion de contrôle).
 */
public final class AppContext {

    private static final AppContext INSTANCE = new AppContext();

    private final ApplicationContext beans = ApplicationContext.getInstance();

    private AppContext() {
    }

    public static AppContext get() {
        return INSTANCE;
    }

    public Session session() {
        return beans.getBean(Session.class);
    }

    public AuthService authService() {
        return beans.getBean(AuthService.class);
    }

    public PatientService patientService() {
        return beans.getBean(PatientService.class);
    }

    public AgendaService agendaService() {
        return beans.getBean(AgendaService.class);
    }

    public FinanceService financeService() {
        return beans.getBean(FinanceService.class);
    }

    public OdontogrammeService odontogrammeService() {
        return beans.getBean(OdontogrammeService.class);
    }

    public StatistiqueService statistiqueService() {
        return beans.getBean(StatistiqueService.class);
    }
}
