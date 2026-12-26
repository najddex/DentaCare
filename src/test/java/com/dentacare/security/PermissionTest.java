package com.dentacare.security;

import com.dentacare.exception.AccessDeniedException;
import com.dentacare.model.Role;
import com.dentacare.model.Utilisateur;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vérifie le tableau « Droits par rôle » du cahier des charges. */
class PermissionTest {

    @Test
    void seulLAdministrateurGereLesUtilisateursEtLeCatalogue() {
        assertTrue(Permission.GERER_UTILISATEURS.autorise(Role.ADMIN));
        assertFalse(Permission.GERER_UTILISATEURS.autorise(Role.DENTISTE));
        assertFalse(Permission.GERER_UTILISATEURS.autorise(Role.SECRETAIRE));
        assertTrue(Permission.GERER_CATALOGUE.autorise(Role.ADMIN));
        assertFalse(Permission.GERER_CATALOGUE.autorise(Role.SECRETAIRE));
    }

    @Test
    void laSecretaireNeConsultePasLeDossierMedicalNiLesStatistiques() {
        assertFalse(Permission.CONSULTER_DOSSIER.autorise(Role.SECRETAIRE));
        assertFalse(Permission.CONSULTER_STATS.autorise(Role.SECRETAIRE));
        assertTrue(Permission.CONSULTER_DOSSIER.autorise(Role.DENTISTE));
    }

    @Test
    void seulLeDentisteSaisitLesActesEtSeulsAdminEtSecretaireFacturent() {
        assertTrue(Permission.SAISIR_ACTES.autorise(Role.DENTISTE));
        assertFalse(Permission.SAISIR_ACTES.autorise(Role.ADMIN));
        assertTrue(Permission.FACTURER.autorise(Role.SECRETAIRE));
        assertFalse(Permission.FACTURER.autorise(Role.DENTISTE));
    }

    @Test
    void toutLePersonnelGereLesRendezVousEtLAgenda() {
        for (Role r : Role.values()) {
            assertTrue(Permission.GERER_RDV.autorise(r));
            assertTrue(Permission.CONSULTER_AGENDA.autorise(r));
        }
    }

    @Test
    void laSessionExigeLeDroitOuLeveUneException() {
        Session session = new Session();
        assertFalse(session.peut(Permission.GERER_RDV), "personne n'est connecté");
        assertThrows(AccessDeniedException.class, () -> session.exiger(Permission.GERER_RDV));

        session.ouvrir(new Utilisateur("nadia", "h", "Nadia", Role.SECRETAIRE));
        assertDoesNotThrow(() -> session.exiger(Permission.GERER_RDV));
        assertThrows(AccessDeniedException.class, () -> session.exiger(Permission.GERER_UTILISATEURS));

        session.fermer();
        assertFalse(session.estOuverte());
    }
}
