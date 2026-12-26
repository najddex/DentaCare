package com.dentacare.service;

import com.dentacare.dao.EtatDentDao;
import com.dentacare.exception.AccessDeniedException;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.EtatDent;
import com.dentacare.model.Role;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OdontogrammeServiceTest {

    private final List<EtatDent> enregistrees = new ArrayList<>();
    private Session session;
    private OdontogrammeService service;

    @BeforeEach
    void preparer() {
        session = new Session();
        service = new OdontogrammeService(new EtatDentDao() {
            public List<EtatDent> findByPatient(long patientId) {
                return enregistrees;
            }

            public void enregistrer(long patientId, EtatDent dent, long dentisteId) {
                enregistrees.add(dent);
            }

            public int changerEtat(long patientId, String ancien, String nouveau) {
                return 0;
            }
        }, session);
    }

    private void connecter(Role role) {
        session.ouvrir(new Utilisateur("u", "h", "U", role));
    }

    @Test
    void leDentisteEnregistreEtLesTextesSontCoupes() {
        connecter(Role.DENTISTE);
        service.enregistrer(1, 16, "Carie", "n".repeat(600), 3, "  " + "t".repeat(60));
        EtatDent d = service.dents(1).get(16);
        assertEquals(500, d.note().length());
        assertEquals(40, d.traitement().length());
    }

    @Test
    void saisieInvalideRefusee() {
        connecter(Role.DENTISTE);
        assertThrows(ValidationException.class, () -> service.enregistrer(1, 19, "Carie", "", 0, ""));
        assertThrows(ValidationException.class, () -> service.enregistrer(1, 16, "Inconnu", "", 0, ""));
        assertThrows(ValidationException.class, () -> service.enregistrer(1, 16, "Carie", "", 16, ""));
    }

    @Test
    void laSecretaireNAPasAccesALOdontogramme() {
        connecter(Role.SECRETAIRE);
        assertThrows(AccessDeniedException.class, () -> service.dents(1));
        assertThrows(AccessDeniedException.class, () -> service.enregistrer(1, 16, "Carie", "", 0, ""));
        assertThrows(AccessDeniedException.class, () -> service.demarrerPlan(1));
    }
}
