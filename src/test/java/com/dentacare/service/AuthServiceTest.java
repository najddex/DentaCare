package com.dentacare.service;

import com.dentacare.exception.AccessDeniedException;
import com.dentacare.exception.AuthenticationException;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.Role;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Session;
import com.dentacare.util.PasswordHasher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    private static String hashAdmin;
    private static String hashDentiste;

    private InMemoryUtilisateurDao dao;
    private Session session;
    private MutableClock horloge;
    private AuthService auth;

    @BeforeAll
    static void calculerLesHash() {
        hashAdmin = PasswordHasher.hash("Admin@123");
        hashDentiste = PasswordHasher.hash("Dentiste@123");
    }

    @BeforeEach
    void preparer() {
        dao = new InMemoryUtilisateurDao();
        dao.save(new Utilisateur("admin", hashAdmin, "Administrateur", Role.ADMIN));
        dao.save(new Utilisateur("dr.karim", hashDentiste, "Dr Karim", Role.DENTISTE));
        session = new Session();
        horloge = new MutableClock();
        auth = new AuthService(dao, session, horloge);
    }

    // ------------------------------------------------------------ compte personnel

    @Test
    void changerMonMotDePasseExigeLAncien() {
        auth.login("admin", "Admin@123");
        assertThrows(ValidationException.class, () -> auth.changerMonMotDePasse("faux", "Nouveau@456", "Nouveau@456"));
        assertThrows(ValidationException.class, () -> auth.changerMonMotDePasse("Admin@123", "Nouveau@456", "autre"));
        auth.changerMonMotDePasse("Admin@123", "Nouveau@456", "Nouveau@456");
        auth.logout();
        assertEquals("admin", auth.login("admin", "Nouveau@456").getLogin());
    }

    @Test
    void codeDeSecoursEstAUsageUnique() {
        auth.login("admin", "Admin@123");
        assertThrows(ValidationException.class, () -> auth.genererCodeSecours("faux"));
        String code = auth.genererCodeSecours("Admin@123");
        assertTrue(auth.aUnCodeSecours());
        auth.logout();
        auth.reinitialiserAvecCode("admin", code, "Dernier@789", "Dernier@789");
        assertEquals("admin", auth.login("admin", "Dernier@789").getLogin());
        auth.logout();
        assertThrows(AuthenticationException.class,
                () -> auth.reinitialiserAvecCode("admin", code, "Autre@12345", "Autre@12345"));
    }

    @Test
    void laDerniereConnexionEstEnregistree() {
        Utilisateur u = auth.login("admin", "Admin@123");
        assertNotEquals(null, dao.findByLogin("admin").orElseThrow().getDerniereConnexion());
        assertEquals(null, u.getConnexionPrecedente());
    }

    // ------------------------------------------------------------ connexion

    @Test
    void connexionReussieOuvreLaSession() {
        Utilisateur u = auth.login("admin", "Admin@123");
        assertEquals("admin", u.getLogin());
        assertTrue(session.estOuverte());
        assertEquals(Role.ADMIN, session.getUtilisateur().getRole());
    }

    @Test
    void lIdentifiantEstInsensibleALaCasseEtAuxEspaces() {
        assertEquals("admin", auth.login("  ADMIN ", "Admin@123").getLogin());
    }

    @Test
    void lePseudoEtLeMotDePasseFauxDonnentLeMemeMessageGenerique() {
        AuthenticationException mauvaisMdp =
                assertThrows(AuthenticationException.class, () -> auth.login("admin", "faux"));
        AuthenticationException inconnu =
                assertThrows(AuthenticationException.class, () -> auth.login("fantome", "Admin@123"));
        assertEquals(AuthService.MESSAGE_ECHEC, mauvaisMdp.getMessage());
        assertEquals(mauvaisMdp.getMessage(), inconnu.getMessage());
        assertFalse(session.estOuverte());
    }

    @Test
    void unCompteDesactiveNePeutPasSeConnecterMemeAvecLeBonMotDePasse() {
        Utilisateur karim = dao.findByLogin("dr.karim").orElseThrow();
        karim.setActif(false);
        dao.update(karim);
        AuthenticationException e =
                assertThrows(AuthenticationException.class, () -> auth.login("dr.karim", "Dentiste@123"));
        assertEquals(AuthService.MESSAGE_ECHEC, e.getMessage());
    }

    @Test
    void apresCinqEchecsLeCompteEstVerrouilleMemeAvecLeBonMotDePasse() {
        for (int i = 0; i < AuthService.MAX_ECHECS; i++) {
            assertThrows(AuthenticationException.class, () -> auth.login("admin", "faux"));
        }
        AuthenticationException e =
                assertThrows(AuthenticationException.class, () -> auth.login("admin", "Admin@123"));
        assertTrue(e.getMessage().startsWith("Trop de tentatives"), e.getMessage());
        assertFalse(session.estOuverte());
    }

    @Test
    void leVerrouillageSeLeveApresLaDuree() {
        for (int i = 0; i < AuthService.MAX_ECHECS; i++) {
            assertThrows(AuthenticationException.class, () -> auth.login("admin", "faux"));
        }
        horloge.avancer(AuthService.DUREE_VERROUILLAGE.plusSeconds(1));
        assertEquals("admin", auth.login("admin", "Admin@123").getLogin());
    }

    @Test
    void uneConnexionReussieRemetLeCompteurAZero() {
        for (int i = 0; i < AuthService.MAX_ECHECS - 1; i++) {
            assertThrows(AuthenticationException.class, () -> auth.login("admin", "faux"));
        }
        auth.login("admin", "Admin@123");
        auth.logout();
        for (int i = 0; i < AuthService.MAX_ECHECS - 1; i++) {
            assertThrows(AuthenticationException.class, () -> auth.login("admin", "faux"));
        }
        assertEquals("admin", auth.login("admin", "Admin@123").getLogin());
    }

    // ---------------------------------------------- gestion des utilisateurs

    @Test
    void unNonAdministrateurNePeutPasGererLesUtilisateurs() {
        auth.login("dr.karim", "Dentiste@123");
        assertThrows(AccessDeniedException.class,
                () -> auth.creerUtilisateur("nouveau", "Nouveau", "Motdepasse1", Role.SECRETAIRE));
        assertThrows(AccessDeniedException.class, () -> auth.listerUtilisateurs());
    }

    @Test
    void onNePeutRienFaireSansEtreConnecte() {
        assertThrows(AccessDeniedException.class, () -> auth.listerUtilisateurs());
    }

    @Test
    void creationValideStockeUnHashEtPermetLaConnexion() {
        auth.login("admin", "Admin@123");
        Utilisateur cree = auth.creerUtilisateur("  Secretaire.Nadia ", " Nadia El Idrissi ", "Secret@123", Role.SECRETAIRE);
        assertEquals("secretaire.nadia", cree.getLogin());
        assertEquals("Nadia El Idrissi", cree.getNomComplet());
        assertNotEquals("Secret@123", cree.getPasswordHash());
        assertTrue(cree.isActif());

        auth.logout();
        assertEquals(Role.SECRETAIRE, auth.login("secretaire.nadia", "Secret@123").getRole());
    }

    @Test
    void creationRefuseIdentifiantDejaUtilise() {
        auth.login("admin", "Admin@123");
        ValidationException e = assertThrows(ValidationException.class,
                () -> auth.creerUtilisateur("DR.KARIM", "Autre", "Motdepasse1", Role.DENTISTE));
        assertEquals("Cet identifiant est déjà utilisé.", e.getMessage());
    }

    @Test
    void creationRefuseMotDePasseCourtIdentifiantInvalideOuChampsVides() {
        auth.login("admin", "Admin@123");
        assertThrows(ValidationException.class, () -> auth.creerUtilisateur("nouveau", "N", "court", Role.DENTISTE));
        assertThrows(ValidationException.class, () -> auth.creerUtilisateur("a b", "N", "Motdepasse1", Role.DENTISTE));
        assertThrows(ValidationException.class, () -> auth.creerUtilisateur("ab", "N", "Motdepasse1", Role.DENTISTE));
        assertThrows(ValidationException.class, () -> auth.creerUtilisateur("nouveau", " ", "Motdepasse1", Role.DENTISTE));
        assertThrows(ValidationException.class, () -> auth.creerUtilisateur("nouveau", "N", "Motdepasse1", null));
    }

    @Test
    void unAdministrateurNePeutPasDesactiverSonPropreCompte() {
        Utilisateur moi = auth.login("admin", "Admin@123");
        assertThrows(ValidationException.class, () -> auth.changerEtat(moi.getId(), false));
        assertTrue(dao.findById(moi.getId()).orElseThrow().isActif());
    }

    @Test
    void desactiverUnCompteLeBloqueEtLeReactiverLeDebloque() {
        auth.login("admin", "Admin@123");
        long idKarim = dao.findByLogin("dr.karim").orElseThrow().getId();

        auth.changerEtat(idKarim, false);
        auth.logout();
        assertThrows(AuthenticationException.class, () -> auth.login("dr.karim", "Dentiste@123"));

        auth.login("admin", "Admin@123");
        auth.changerEtat(idKarim, true);
        auth.logout();
        assertEquals("dr.karim", auth.login("dr.karim", "Dentiste@123").getLogin());
    }

    @Test
    void reinitialiserLeMotDePasseChangeLeHashEtDeverrouilleLeCompte() {
        for (int i = 0; i < AuthService.MAX_ECHECS; i++) {
            assertThrows(AuthenticationException.class, () -> auth.login("dr.karim", "faux"));
        }
        auth.login("admin", "Admin@123");
        long idKarim = dao.findByLogin("dr.karim").orElseThrow().getId();
        assertThrows(ValidationException.class, () -> auth.reinitialiserMotDePasse(idKarim, "court"));
        auth.reinitialiserMotDePasse(idKarim, "NouveauMdp@1");
        auth.logout();

        assertThrows(AuthenticationException.class, () -> auth.login("dr.karim", "Dentiste@123"));
        assertEquals("dr.karim", auth.login("dr.karim", "NouveauMdp@1").getLogin());
    }

    /** Horloge réglable pour tester le verrouillage sans attendre. */
    private static final class MutableClock extends Clock {
        private Instant maintenant = Instant.parse("2026-11-10T09:00:00Z");

        void avancer(Duration duree) {
            maintenant = maintenant.plus(duree);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return maintenant;
        }
    }
}
