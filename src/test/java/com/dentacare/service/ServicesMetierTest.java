package com.dentacare.service;

import com.dentacare.exception.AccessDeniedException;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.Acte;
import com.dentacare.model.ActeRealise;
import com.dentacare.model.Facture;
import com.dentacare.model.ModePaiement;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.Role;
import com.dentacare.model.StatutFacture;
import com.dentacare.model.StatutRdv;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Session;
import com.dentacare.service.FinanceService.LigneSaisie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règles de gestion RG3 à RG11 des modules Patient, Agenda et Finance (DAO en mémoire). */
class ServicesMetierTest {

    // « Aujourd'hui » = lundi 7 décembre 2026, 09:00 (UTC)
    private static final Clock HORLOGE = Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneOffset.UTC);

    private InMemoryDaos.Patients patients;
    private InMemoryDaos.Rdvs rdvs;
    private InMemoryDaos.Actes actes;
    private InMemoryDaos.ActesRealises actesRealises;
    private InMemoryDaos.Factures factures;
    private InMemoryDaos.Paiements paiements;
    private InMemoryUtilisateurDao utilisateurs;
    private Session session;
    private PatientService patientService;
    private AgendaService agenda;
    private FinanceService finance;
    private Utilisateur admin;
    private Utilisateur dentiste;
    private Utilisateur secretaire;

    @BeforeEach
    void preparer() {
        patients = new InMemoryDaos.Patients();
        rdvs = new InMemoryDaos.Rdvs();
        actes = new InMemoryDaos.Actes();
        actesRealises = new InMemoryDaos.ActesRealises();
        factures = new InMemoryDaos.Factures(actesRealises);
        paiements = new InMemoryDaos.Paiements(factures);
        utilisateurs = new InMemoryUtilisateurDao();
        session = new Session();
        admin = compte("admin", Role.ADMIN);
        dentiste = compte("dr.karim", Role.DENTISTE);
        secretaire = compte("nadia", Role.SECRETAIRE);
        patientService = new PatientService(patients, rdvs, actesRealises, factures, session, HORLOGE);
        agenda = new AgendaService(rdvs, patients, utilisateurs, actes, actesRealises, session, HORLOGE);
        finance = new FinanceService(factures, paiements, actes, actesRealises, patients, session, HORLOGE);
        session.ouvrir(secretaire);
    }

    private Utilisateur compte(String login, Role role) {
        Utilisateur u = new Utilisateur();
        u.setLogin(login);
        u.setNomComplet(login);
        u.setPasswordHash("x");
        u.setRole(role);
        u.setActif(true);
        return utilisateurs.save(u);
    }

    private Patient patient(String nom) {
        Patient p = new Patient();
        p.setNom(nom);
        p.setPrenom("youssef");
        p.setDateNaissance(LocalDate.of(1990, 4, 12));
        p.setTelephone("0661234567");
        return patientService.creer(p);
    }

    private static LocalDateTime lundi(int h, int min) {
        return LocalDateTime.of(2026, 12, 14, h, min);
    }

    // ------------------------------------------------------------------ patients

    @Test
    void creerPatientNormaliseEtGenereLeNumero() {
        Patient p = patient("alaoui");
        assertEquals("ALAOUI", p.getNom());
        assertEquals("Youssef", p.getPrenom());
        assertEquals("DOS-000001", p.getNumeroDossier());
        assertEquals(LocalDate.of(2026, 12, 7), p.getDateCreation());
    }

    @Test
    void patientInvalideEstRefuse() {
        Patient p = new Patient();
        p.setNom("A");
        p.setPrenom("B");
        p.setDateNaissance(LocalDate.of(2030, 1, 1));
        assertThrows(ValidationException.class, () -> patientService.creer(p));
        p.setDateNaissance(LocalDate.of(1990, 1, 1));
        p.setEmail("pas-un-email");
        assertThrows(ValidationException.class, () -> patientService.creer(p));
        p.setEmail(null);
        p.setTelephone("abc");
        assertThrows(ValidationException.class, () -> patientService.creer(p));
    }

    @Test
    void archiverCacheLePatientMaisGardeLesDonnees() {
        Patient p = patient("alaoui");
        session.ouvrir(dentiste);
        patientService.archiver(p.getId());
        assertTrue(patientService.rechercher("", false).isEmpty());
        assertEquals(1, patientService.rechercher("", true).size());
        patientService.restaurer(p.getId());
        assertEquals(1, patientService.rechercher("alaoui", false).size());
    }

    @Test
    void lesDroitsDuDossierSontRespectes() {
        Patient p = patient("alaoui");
        assertThrows(AccessDeniedException.class, () -> patientService.dossier(p.getId()));
        assertThrows(AccessDeniedException.class, () -> patientService.archiver(p.getId()));
        session.ouvrir(dentiste);
        assertEquals(p.getId(), patientService.dossier(p.getId()).patient().getId());
    }

    // ------------------------------------------------------------------ agenda

    @Test
    void planifierEtLireLeRdvDuJour() {
        Patient p = patient("alaoui");
        RendezVous r = agenda.planifier(p.getId(), dentiste.getId(), lundi(10, 0), 30, "Détartrage");
        assertEquals(StatutRdv.PLANIFIE, r.getStatut());
        assertEquals(1, agenda.rendezVousDuJour(LocalDate.of(2026, 12, 14)).size());
        assertEquals(1, agenda.rendezVousSemaine(LocalDate.of(2026, 12, 16)).size());
        assertEquals(0, agenda.rendezVousSemaine(LocalDate.of(2026, 12, 21)).size());
    }

    @Test
    void rg4HorairesEtPasse() {
        Patient p = patient("alaoui");
        long pid = p.getId();
        long did = dentiste.getId();
        assertThrows(ValidationException.class, () -> agenda.planifier(pid, did, lundi(7, 45), 30, null));
        assertThrows(ValidationException.class, () -> agenda.planifier(pid, did, lundi(16, 45), 30, null));
        assertThrows(ValidationException.class, () -> agenda.planifier(pid, did, LocalDateTime.of(2026, 12, 13, 10, 0), 30, null)); // dimanche
        assertThrows(ValidationException.class, () -> agenda.planifier(pid, did, LocalDateTime.of(2026, 12, 7, 8, 30), 30, null)); // passé
        agenda.planifier(pid, did, lundi(16, 30), 30, null); // finit pile à 17:00
        agenda.planifier(pid, did, LocalDateTime.of(2026, 12, 19, 9, 0), 30, null); // samedi
    }

    @Test
    void rg5ConflitEtCreneauLibereParAnnulation() {
        Patient p1 = patient("alaoui");
        Patient p2 = patient("bennani");
        RendezVous r = agenda.planifier(p1.getId(), dentiste.getId(), lundi(10, 0), 60, null);
        assertThrows(ValidationException.class, () -> agenda.planifier(p2.getId(), dentiste.getId(), lundi(10, 30), 30, null));
        agenda.planifier(p2.getId(), dentiste.getId(), lundi(11, 0), 30, null); // consécutif : OK
        agenda.changerStatut(r.getId(), StatutRdv.ANNULE);
        agenda.planifier(p2.getId(), dentiste.getId(), lundi(10, 30), 30, null); // créneau libéré
    }

    @Test
    void rg3PatientArchiveSansRdv() {
        Patient p = patient("alaoui");
        session.ouvrir(admin);
        patientService.archiver(p.getId());
        session.ouvrir(secretaire);
        assertThrows(ValidationException.class, () -> agenda.planifier(p.getId(), dentiste.getId(), lundi(10, 0), 30, null));
    }

    @Test
    void modifierEtStatutsDefinitifs() {
        Patient p = patient("alaoui");
        RendezVous r = agenda.planifier(p.getId(), dentiste.getId(), lundi(10, 0), 30, null);
        agenda.modifier(r.getId(), p.getId(), dentiste.getId(), lundi(14, 0), 45, "Contrôle");
        assertEquals(lundi(14, 0), rdvs.findById(r.getId()).orElseThrow().getDateHeure());
        agenda.changerStatut(r.getId(), StatutRdv.TERMINE);
        assertThrows(ValidationException.class, () -> agenda.changerStatut(r.getId(), StatutRdv.ANNULE));
        assertThrows(ValidationException.class,
                () -> agenda.modifier(r.getId(), p.getId(), dentiste.getId(), lundi(15, 0), 30, null));
    }

    @Test
    void seuleLeDentisteSaisitLesActes() {
        Acte a = actes.save(new Acte("Détartrage", new BigDecimal("400.00")));
        Patient p = patient("alaoui");
        RendezVous r = agenda.planifier(p.getId(), dentiste.getId(), lundi(10, 0), 30, null);
        assertThrows(AccessDeniedException.class, () -> agenda.saisirActe(r.getId(), a.getId(), 1));
        session.ouvrir(dentiste);
        ActeRealise ar = agenda.saisirActe(r.getId(), a.getId(), 2);
        assertEquals(new BigDecimal("800.00"), ar.getMontant());
        a.setPrix(new BigDecimal("500.00")); // changement de tarif : prix déjà copié (RG6)
        assertEquals(new BigDecimal("400.00"), agenda.actesDuRendezVous(r.getId()).get(0).getPrixUnitaire());
    }

    // ------------------------------------------------------------------ finance

    private Facture factureDe(Patient p, Acte a, int qte) {
        return finance.creerFacture(p.getId(), List.of(new LigneSaisie(a.getId(), qte)));
    }

    @Test
    void rg6PrixCopieEtTotal() {
        Acte a = actes.save(new Acte("Consultation", new BigDecimal("200.00")));
        Patient p = patient("alaoui");
        Facture f = factureDe(p, a, 3);
        assertEquals(new BigDecimal("600.00"), f.getTotal());
        a.setPrix(new BigDecimal("999.00"));
        assertEquals(new BigDecimal("600.00"), factures.findById(f.getId()).orElseThrow().getTotal());
        assertEquals("FAC-000001", f.getNumero());
    }

    @Test
    void rg7Rg8PaiementsPartielsEtStatuts() {
        Acte a = actes.save(new Acte("Couronne", new BigDecimal("2500.00")));
        Patient p = patient("alaoui");
        Facture f = factureDe(p, a, 1);
        finance.enregistrerPaiement(f.getId(), new BigDecimal("1000"), ModePaiement.ESPECES);
        assertEquals(StatutFacture.PARTIELLE, factures.findById(f.getId()).orElseThrow().getStatut());
        assertThrows(ValidationException.class,
                () -> finance.enregistrerPaiement(f.getId(), new BigDecimal("1500.01"), ModePaiement.CARTE));
        assertThrows(ValidationException.class,
                () -> finance.enregistrerPaiement(f.getId(), BigDecimal.ZERO, ModePaiement.CARTE));
        finance.enregistrerPaiement(f.getId(), new BigDecimal("1500"), ModePaiement.CHEQUE);
        Facture soldee = factures.findById(f.getId()).orElseThrow();
        assertEquals(StatutFacture.PAYEE, soldee.getStatut());
        assertEquals(0, soldee.getReste().signum());
        assertThrows(ValidationException.class,
                () -> finance.enregistrerPaiement(f.getId(), new BigDecimal("1"), ModePaiement.CARTE));
    }

    @Test
    void rg9FactureAvecPaiementNonSupprimable() {
        Acte a = actes.save(new Acte("Consultation", new BigDecimal("200.00")));
        Patient p = patient("alaoui");
        Facture f = factureDe(p, a, 1);
        finance.enregistrerPaiement(f.getId(), new BigDecimal("50"), ModePaiement.ESPECES);
        assertThrows(ValidationException.class, () -> finance.supprimerFacture(f.getId()));
        Facture g = factureDe(p, a, 1);
        finance.supprimerFacture(g.getId());
        assertFalse(factures.findById(g.getId()).isPresent());
    }

    @Test
    void facturerLesActesRealisesPuisImpayes() {
        Acte a = actes.save(new Acte("Détartrage", new BigDecimal("400.00")));
        Patient p = patient("alaoui");
        session.ouvrir(dentiste);
        RendezVous r = agenda.planifier(p.getId(), dentiste.getId(), lundi(10, 0), 30, null);
        ActeRealise ar = agenda.saisirActe(r.getId(), a.getId(), 1);
        session.ouvrir(secretaire);
        assertEquals(1, finance.actesAFacturer(p.getId()).size());
        Facture f = finance.facturerActesRealises(p.getId(), List.of(ar.getId()));
        assertEquals(new BigDecimal("400.00"), f.getTotal());
        assertEquals(0, finance.actesAFacturer(p.getId()).size());
        assertEquals(new BigDecimal("400.00"), finance.totalImpayes());
        assertThrows(ValidationException.class, () -> finance.facturerActesRealises(p.getId(), List.of(ar.getId())));
        finance.supprimerFacture(f.getId()); // l'acte redevient à facturer
        assertEquals(1, finance.actesAFacturer(p.getId()).size());
    }

    @Test
    void rg10CatalogueReserveAAdmin() {
        assertThrows(AccessDeniedException.class, () -> finance.creerActe("Test", BigDecimal.TEN));
        session.ouvrir(admin);
        Acte a = finance.creerActe("Blanchiment", new BigDecimal("1800"));
        assertEquals(new BigDecimal("1800.00"), a.getPrix());
        assertThrows(ValidationException.class, () -> finance.creerActe("X", new BigDecimal("-1")));
        assertThrows(ValidationException.class, () -> finance.creerActe(" ", BigDecimal.ONE));
    }

    @Test
    void factureVideOuTotalNulEstRefuse() {
        Patient p = patient("alaoui");
        assertThrows(ValidationException.class, () -> finance.creerFacture(p.getId(), List.of()));
        Acte gratuit = actes.save(new Acte("Geste commercial", BigDecimal.ZERO));
        assertThrows(ValidationException.class, () -> factureDe(p, gratuit, 1));
    }
}
