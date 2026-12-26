package com.dentacare.ui;

import com.dentacare.security.Permission;
import com.dentacare.security.Session;

import static com.dentacare.security.Permission.CONSULTER_AGENDA;
import static com.dentacare.security.Permission.CONSULTER_DOSSIER;
import static com.dentacare.security.Permission.CONSULTER_STATS;
import static com.dentacare.security.Permission.CREER_MODIFIER_PATIENT;
import static com.dentacare.security.Permission.FACTURER;
import static com.dentacare.security.Permission.GERER_CATALOGUE;
import static com.dentacare.security.Permission.GERER_RDV;
import static com.dentacare.security.Permission.GERER_UTILISATEURS;
import static com.dentacare.security.Permission.SAISIR_ACTES;
import static com.dentacare.security.Permission.SUIVRE_IMPAYES;

/**
 * Entrées du menu de navigation. Un module est visible si l'utilisateur possède au moins une des
 * permissions listées. Les fonctionnalités reprennent les identifiants du cahier des charges.
 */
public enum AppModule {

    ACCUEIL("Accueil", 0, new Permission[0]),

    PATIENTS("Patients", 2, new Permission[]{CREER_MODIFIER_PATIENT, CONSULTER_DOSSIER},
            "PAT-1  Créer un patient (n° de dossier généré automatiquement)",
            "PAT-2  Modifier un patient",
            "PAT-3  Rechercher par nom, téléphone ou n° de dossier",
            "PAT-4  Dossier patient (antécédents, RDV, actes, factures, solde)",
            "PAT-5  Archiver un patient (jamais supprimé)"),

    AGENDA("Agenda / RDV", 3, new Permission[]{CONSULTER_AGENDA, GERER_RDV},
            "RDV-1  Planifier un rendez-vous",
            "RDV-2  Détection des conflits d'horaire",
            "RDV-3  Modifier / reporter",
            "RDV-4  Statuts et annulation",
            "RDV-5  Vue agenda jour et semaine, couleur selon le type de soin",
            "RDV-6  Rendez-vous du jour à l'ouverture"),

    FINANCE("Finance", 4, new Permission[]{FACTURER, SUIVRE_IMPAYES, GERER_CATALOGUE, SAISIR_ACTES},
            "FIN-1  Catalogue d'actes et tarifs",
            "FIN-2  Actes réalisés (dentiste)",
            "FIN-3  Facturation (lignes, total calculé)",
            "FIN-4  Paiements totaux ou partiels",
            "FIN-5  Suivi des impayés",
            "FIN-6  Export de facture en PDF"),

    STATISTIQUES("Statistiques", 5, new Permission[]{CONSULTER_STATS},
            "STA-1  Activité : nouveaux patients et rendez-vous",
            "STA-2  Taux d'annulation et d'absence",
            "STA-3  Chiffre d'affaires mensuel et total des impayés",
            "STA-4  Actes les plus fréquents",
            "STA-5  Choix de la période et export CSV"),

    UTILISATEURS("Utilisateurs", 1, new Permission[]{GERER_UTILISATEURS});

    private final String libelle;
    private final int sprint;
    private final Permission[] permissions;
    private final String[] fonctionnalites;

    AppModule(String libelle, int sprint, Permission[] permissions, String... fonctionnalites) {
        this.libelle = libelle;
        this.sprint = sprint;
        this.permissions = permissions;
        this.fonctionnalites = fonctionnalites;
    }

    public String getLibelle() {
        return libelle;
    }

    public int getSprint() {
        return sprint;
    }

    public String[] getFonctionnalites() {
        return fonctionnalites.clone();
    }

    /** Vrai si l'utilisateur connecté peut voir ce module (aucune permission listée = tous). */
    public boolean accessiblePour(Session session) {
        if (permissions.length == 0) {
            return true;
        }
        for (Permission p : permissions) {
            if (session.peut(p)) {
                return true;
            }
        }
        return false;
    }
}
