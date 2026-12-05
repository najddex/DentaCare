package com.dentacare.service;

import com.dentacare.dao.ActeDao;
import com.dentacare.dao.ActeRealiseDao;
import com.dentacare.dao.PatientDao;
import com.dentacare.dao.RendezVousDao;
import com.dentacare.dao.UtilisateurDao;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.Acte;
import com.dentacare.model.ActeRealise;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.Role;
import com.dentacare.model.StatutRdv;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Module Agenda / RDV : planification, conflits, statuts, vues, saisie des actes (RDV-1 à RDV-6, FIN-2, RG3 à RG5). */
public class AgendaService {

    public static final LocalTime OUVERTURE = LocalTime.of(8, 0);
    public static final LocalTime FERMETURE = LocalTime.of(17, 0);
    public static final int DUREE_MIN = 10;
    public static final int DUREE_MAX = 240;

    private final RendezVousDao rendezVousDao;
    private final PatientDao patientDao;
    private final UtilisateurDao utilisateurDao;
    private final ActeDao acteDao;
    private final ActeRealiseDao acteRealiseDao;
    private final Session session;
    private final Clock horloge;

    public AgendaService(RendezVousDao rendezVousDao, PatientDao patientDao, UtilisateurDao utilisateurDao,
                         ActeDao acteDao, ActeRealiseDao acteRealiseDao, Session session) {
        this(rendezVousDao, patientDao, utilisateurDao, acteDao, acteRealiseDao, session, Clock.systemDefaultZone());
    }

    public AgendaService(RendezVousDao rendezVousDao, PatientDao patientDao, UtilisateurDao utilisateurDao,
                         ActeDao acteDao, ActeRealiseDao acteRealiseDao, Session session, Clock horloge) {
        this.rendezVousDao = rendezVousDao;
        this.patientDao = patientDao;
        this.utilisateurDao = utilisateurDao;
        this.acteDao = acteDao;
        this.acteRealiseDao = acteRealiseDao;
        this.session = session;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------------ consultation

    public List<Utilisateur> dentistes() {
        session.exiger(Permission.CONSULTER_AGENDA);
        return utilisateurDao.findAll().stream()
                .filter(u -> u.getRole() == Role.DENTISTE && u.isActif()).toList();
    }

    public List<RendezVous> rendezVousDuJour() {
        return rendezVousDuJour(LocalDate.now(horloge));
    }

    public List<RendezVous> rendezVousDuJour(LocalDate jour) {
        session.exiger(Permission.CONSULTER_AGENDA);
        return rendezVousDao.findByDate(jour);
    }

    /** Rendez-vous de la semaine contenant {@code jour} (du lundi au dimanche). */
    public List<RendezVous> rendezVousSemaine(LocalDate jour) {
        session.exiger(Permission.CONSULTER_AGENDA);
        LocalDate lundi = lundi(jour);
        return rendezVousDao.findEntre(lundi, lundi.plusDays(7));
    }

    public static LocalDate lundi(LocalDate jour) {
        return jour.minusDays(jour.getDayOfWeek().getValue() - 1L);
    }

    public List<Patient> patientsDisponibles() {
        session.exiger(Permission.GERER_RDV);
        return patientDao.rechercher("", false);
    }

    // ------------------------------------------------------------------ planification

    public RendezVous planifier(long patientId, long dentisteId, LocalDateTime dateHeure, int dureeMinutes, String motif) {
        session.exiger(Permission.GERER_RDV);
        RendezVous rdv = construire(new RendezVous(), patientId, dentisteId, dateHeure, dureeMinutes, motif);
        return rendezVousDao.save(rdv);
    }

    public RendezVous modifier(long rdvId, long patientId, long dentisteId, LocalDateTime dateHeure, int dureeMinutes,
                               String motif) {
        session.exiger(Permission.GERER_RDV);
        RendezVous rdv = charger(rdvId);
        if (estFinal(rdv.getStatut())) {
            throw new ValidationException("Un rendez-vous " + rdv.getStatut().getLibelle().toLowerCase()
                    + " ne peut plus être modifié.");
        }
        construire(rdv, patientId, dentisteId, dateHeure, dureeMinutes, motif);
        rendezVousDao.update(rdv);
        return rdv;
    }

    /** Change le statut (RDV-4). Un rendez-vous terminé, annulé ou absent est définitif. */
    public RendezVous changerStatut(long rdvId, StatutRdv nouveau) {
        session.exiger(Permission.GERER_RDV);
        RendezVous rdv = charger(rdvId);
        if (rdv.getStatut() == nouveau) {
            return rdv;
        }
        if (estFinal(rdv.getStatut())) {
            throw new ValidationException("Le statut « " + rdv.getStatut().getLibelle() + " » est définitif.");
        }
        if (nouveau == StatutRdv.PLANIFIE) {
            throw new ValidationException("Un rendez-vous ne peut pas revenir au statut « Planifié ».");
        }
        rdv.setStatut(nouveau);
        rendezVousDao.update(rdv);
        return rdv;
    }

    // ------------------------------------------------------------------ actes réalisés (FIN-2)

    public List<Acte> catalogue() {
        return acteDao.findAll();
    }

    /** Le dentiste enregistre un acte réalisé pendant un rendez-vous ; le prix est copié du catalogue (RG6). */
    public ActeRealise saisirActe(long rdvId, long acteId, int quantite) {
        session.exiger(Permission.SAISIR_ACTES);
        RendezVous rdv = charger(rdvId);
        if (rdv.getStatut() == StatutRdv.ANNULE || rdv.getStatut() == StatutRdv.ABSENT) {
            throw new ValidationException("Aucun acte ne peut être saisi sur un rendez-vous annulé ou absent.");
        }
        if (quantite < 1 || quantite > 32) {
            throw new ValidationException("La quantité doit être comprise entre 1 et 32.");
        }
        Acte acte = acteDao.findById(acteId).orElseThrow(() -> new ValidationException("Acte introuvable."));
        ActeRealise ar = new ActeRealise();
        ar.setPatient(rdv.getPatient());
        ar.setActe(acte);
        ar.setDentiste(session.getUtilisateur());
        ar.setRdvId(rdv.getId());
        ar.setDate(rdv.getDateHeure().toLocalDate());
        ar.setQuantite(quantite);
        ar.setPrixUnitaire(acte.getPrix());
        return acteRealiseDao.save(ar);
    }

    public List<ActeRealise> actesDuRendezVous(long rdvId) {
        session.exiger(Permission.CONSULTER_AGENDA);
        return acteRealiseDao.findByRdv(rdvId);
    }

    public void supprimerActe(long acteRealiseId) {
        session.exiger(Permission.SAISIR_ACTES);
        ActeRealise ar = acteRealiseDao.findById(acteRealiseId)
                .orElseThrow(() -> new ValidationException("Acte introuvable."));
        if (ar.isFacture()) {
            throw new ValidationException("Cet acte est déjà facturé : il ne peut plus être supprimé.");
        }
        acteRealiseDao.delete(acteRealiseId);
    }

    // ------------------------------------------------------------------ règles

    private RendezVous construire(RendezVous rdv, long patientId, long dentisteId, LocalDateTime dateHeure,
                                  int duree, String motif) {
        Patient patient = patientDao.findById(patientId).orElseThrow(() -> new ValidationException("Patient introuvable."));
        if (patient.isArchive()) {
            throw new ValidationException("Ce patient est archivé : aucun rendez-vous ne peut être pris (RG3).");
        }
        Utilisateur dentiste = utilisateurDao.findById(dentisteId)
                .filter(u -> u.getRole() == Role.DENTISTE && u.isActif())
                .orElseThrow(() -> new ValidationException("Dentiste introuvable ou inactif."));
        if (dateHeure == null) {
            throw new ValidationException("La date et l'heure sont obligatoires.");
        }
        if (duree < DUREE_MIN || duree > DUREE_MAX) {
            throw new ValidationException("La durée doit être comprise entre " + DUREE_MIN + " et " + DUREE_MAX + " minutes.");
        }
        verifierHoraires(dateHeure, duree);
        if (dateHeure.isBefore(LocalDateTime.now(horloge))) {
            throw new ValidationException("Impossible de planifier un rendez-vous dans le passé (RG4).");
        }
        String m = motif == null ? null : motif.trim();
        if (m != null && m.length() > 255) {
            throw new ValidationException("Le motif est trop long (255 caractères maximum).");
        }
        rdv.setPatient(patient);
        rdv.setDentiste(dentiste);
        rdv.setDateHeure(dateHeure);
        rdv.setDureeMinutes(duree);
        rdv.setMotif(m == null || m.isEmpty() ? null : m);
        if (rendezVousDao.existeConflit(rdv)) {
            throw new ValidationException("Conflit d'horaire : " + dentiste.getNomComplet()
                    + " a déjà un rendez-vous sur ce créneau (RG5).");
        }
        return rdv;
    }

    /** RG4 : du lundi au samedi, entre 08:00 et 17:00 (le rendez-vous doit se terminer avant la fermeture). */
    static void verifierHoraires(LocalDateTime debut, int duree) {
        if (debut.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ValidationException("Le cabinet est fermé le dimanche (RG4).");
        }
        LocalDateTime fin = debut.plusMinutes(duree);
        if (debut.toLocalTime().isBefore(OUVERTURE) || !fin.toLocalDate().equals(debut.toLocalDate())
                || fin.toLocalTime().isAfter(FERMETURE)) {
            throw new ValidationException("Le rendez-vous doit avoir lieu entre 08:00 et 17:00 (RG4).");
        }
    }

    private RendezVous charger(long rdvId) {
        return rendezVousDao.findById(rdvId).orElseThrow(() -> new ValidationException("Rendez-vous introuvable."));
    }

    private static boolean estFinal(StatutRdv s) {
        return s == StatutRdv.TERMINE || s == StatutRdv.ANNULE || s == StatutRdv.ABSENT;
    }
}
