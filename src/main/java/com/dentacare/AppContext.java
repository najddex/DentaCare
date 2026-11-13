package com.dentacare;

import com.dentacare.dao.UtilisateurDao;
import com.dentacare.dao.jdbc.UtilisateurDaoJdbc;
import com.dentacare.security.Session;
import com.dentacare.service.AuthService;

/**
 * Assemblage de l'application : crée les DAO JDBC, les services et la session, et les met à
 * disposition de l'interface. C'est le seul endroit qui connaît les implémentations JDBC.
 *
 * <p><b>Équipe :</b> chaque module ajoute ses lignes dans SON bloc ci-dessous (un bloc par
 * module, séparés par des lignes vides) pour limiter les conflits de fusion git.
 */
public final class AppContext {

    private static final AppContext INSTANCE = new AppContext();

    private final Session session = new Session();

    // ---- Module Auth (Sprint 1) -------------------------------------------------------------
    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();
    private final AuthService authService = new AuthService(utilisateurDao, session);

    // ---- Module Patient (Sprint 2) : PatientDaoJdbc, PatientService ...
    // private final PatientDao patientDao = new PatientDaoJdbc();
    // private final PatientService patientService = new PatientService(patientDao, session);

    // ---- Module Agenda / RDV (Sprint 3) : RendezVousDaoJdbc, AgendaService ...

    // ---- Module Finance (Sprint 4) : ActeDaoJdbc, FactureDaoJdbc, PaiementDaoJdbc, FinanceService ...

    // ---- Module Statistiques (Sprint 5) : StatistiqueService ...

    private AppContext() {
    }

    public static AppContext get() {
        return INSTANCE;
    }

    public Session session() {
        return session;
    }

    public AuthService authService() {
        return authService;
    }
}
