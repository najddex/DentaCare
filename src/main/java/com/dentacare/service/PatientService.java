package com.dentacare.service;

import com.dentacare.dao.ActeRealiseDao;
import com.dentacare.dao.FactureDao;
import com.dentacare.dao.PatientDao;
import com.dentacare.dao.RendezVousDao;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.ActeRealise;
import com.dentacare.model.Facture;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

/** Module Patient : dossiers, recherche, archivage (PAT-1 à PAT-5, RG3). */
public class PatientService {

    private static final Pattern TELEPHONE = Pattern.compile("[0-9+ .()-]{8,20}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    /** Vue complète d'un dossier : identité, historique des rendez-vous, actes et factures. */
    public record Dossier(Patient patient, List<RendezVous> rendezVous, List<ActeRealise> actes, List<Facture> factures) {
    }

    private final PatientDao patientDao;
    private final RendezVousDao rendezVousDao;
    private final ActeRealiseDao acteRealiseDao;
    private final FactureDao factureDao;
    private final Session session;
    private final Clock horloge;

    public PatientService(PatientDao patientDao, RendezVousDao rendezVousDao, ActeRealiseDao acteRealiseDao,
                          FactureDao factureDao, Session session) {
        this(patientDao, rendezVousDao, acteRealiseDao, factureDao, session, Clock.systemDefaultZone());
    }

    public PatientService(PatientDao patientDao, RendezVousDao rendezVousDao, ActeRealiseDao acteRealiseDao,
                          FactureDao factureDao, Session session, Clock horloge) {
        this.patientDao = patientDao;
        this.rendezVousDao = rendezVousDao;
        this.acteRealiseDao = acteRealiseDao;
        this.factureDao = factureDao;
        this.session = session;
        this.horloge = horloge;
    }

    /** Recherche par nom, prénom, téléphone ou n° de dossier ; texte vide = tous les patients. */
    public List<Patient> rechercher(String texte, boolean inclureArchives) {
        session.exiger(Permission.CREER_MODIFIER_PATIENT);
        return patientDao.rechercher(texte, inclureArchives);
    }

    public Patient creer(Patient saisie) {
        session.exiger(Permission.CREER_MODIFIER_PATIENT);
        Patient p = nettoyer(saisie);
        p.setId(0);
        p.setArchive(false);
        p.setDateCreation(LocalDate.now(horloge));
        return patientDao.save(p);
    }

    public Patient modifier(Patient saisie) {
        session.exiger(Permission.CREER_MODIFIER_PATIENT);
        Patient existant = patientDao.findById(saisie.getId())
                .orElseThrow(() -> new ValidationException("Patient introuvable."));
        Patient p = nettoyer(saisie);
        p.setId(existant.getId());
        p.setNumeroDossier(existant.getNumeroDossier());
        p.setArchive(existant.isArchive());
        p.setDateCreation(existant.getDateCreation());
        patientDao.update(p);
        return p;
    }

    /** Archive le patient : il disparaît des listes et n'accepte plus de rendez-vous, mais ses données sont conservées. */
    public void archiver(long patientId) {
        session.exiger(Permission.ARCHIVER_PATIENT);
        changerArchive(patientId, true);
    }

    public void restaurer(long patientId) {
        session.exiger(Permission.ARCHIVER_PATIENT);
        changerArchive(patientId, false);
    }

    public Dossier dossier(long patientId) {
        session.exiger(Permission.CONSULTER_DOSSIER);
        Patient p = patientDao.findById(patientId).orElseThrow(() -> new ValidationException("Patient introuvable."));
        return new Dossier(p, rendezVousDao.findByPatient(patientId), acteRealiseDao.findByPatient(patientId),
                factureDao.findByPatient(patientId));
    }

    // ------------------------------------------------------------------ interne

    private void changerArchive(long patientId, boolean archive) {
        Patient p = patientDao.findById(patientId).orElseThrow(() -> new ValidationException("Patient introuvable."));
        p.setArchive(archive);
        patientDao.update(p);
    }

    private Patient nettoyer(Patient s) {
        Patient p = new Patient();
        p.setNom(obligatoire(s.getNom(), "Le nom", 80).toUpperCase());
        p.setPrenom(capitaliser(obligatoire(s.getPrenom(), "Le prénom", 80)));
        LocalDate naissance = s.getDateNaissance();
        if (naissance == null) {
            throw new ValidationException("La date de naissance est obligatoire.");
        }
        if (naissance.isAfter(LocalDate.now(horloge)) || naissance.isBefore(LocalDate.of(1900, 1, 1))) {
            throw new ValidationException("La date de naissance n'est pas valide.");
        }
        p.setDateNaissance(naissance);
        String tel = vide(s.getTelephone());
        if (tel != null && !TELEPHONE.matcher(tel).matches()) {
            throw new ValidationException("Le numéro de téléphone n'est pas valide (8 à 20 chiffres).");
        }
        p.setTelephone(tel);
        String email = vide(s.getEmail());
        if (email != null && (email.length() > 120 || !EMAIL.matcher(email).matches())) {
            throw new ValidationException("L'adresse e-mail n'est pas valide.");
        }
        p.setEmail(email);
        String adresse = vide(s.getAdresse());
        if (adresse != null && adresse.length() > 255) {
            throw new ValidationException("L'adresse est trop longue (255 caractères maximum).");
        }
        p.setAdresse(adresse);
        p.setAntecedents(vide(s.getAntecedents()));
        return p;
    }

    private static String obligatoire(String valeur, String champ, int max) {
        String v = vide(valeur);
        if (v == null) {
            throw new ValidationException(champ + " est obligatoire.");
        }
        if (v.length() > max) {
            throw new ValidationException(champ + " est trop long (" + max + " caractères maximum).");
        }
        return v;
    }

    private static String vide(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String capitaliser(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
