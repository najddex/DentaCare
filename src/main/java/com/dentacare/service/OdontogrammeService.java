package com.dentacare.service;

import com.dentacare.dao.EtatDentDao;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.EtatDent;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Odontogramme : consultation et saisie de l'état des dents d'un patient. */
public class OdontogrammeService {

    /** États possibles d'une dent ; l'ordre correspond aux couleurs de l'interface. */
    public static final List<String> ETATS = List.of(
            "Saine", "Carie", "En traitement", "Obturée", "Couronne", "Absente", "Dévitalisée");

    private final EtatDentDao etatDentDao;
    private final Session session;

    public OdontogrammeService(EtatDentDao etatDentDao, Session session) {
        this.etatDentDao = etatDentDao;
        this.session = session;
    }

    /** Fiches enregistrées, indexées par numéro de dent (une dent absente de la map est saine). */
    public Map<Integer, EtatDent> dents(long patientId) {
        session.exiger(Permission.CONSULTER_DOSSIER);
        Map<Integer, EtatDent> dents = new LinkedHashMap<>();
        etatDentDao.findByPatient(patientId).forEach(d -> dents.put(d.dent(), d));
        return dents;
    }

    public void enregistrer(long patientId, int dent, String etat, String note, int poche, String traitement) {
        session.exiger(Permission.SAISIR_ACTES);
        int quadrant = dent / 10;
        int position = dent % 10;
        if (quadrant < 1 || quadrant > 4 || position < 1 || position > 8) {
            throw new ValidationException("Numéro de dent invalide : " + dent + ".");
        }
        if (etat == null || !ETATS.contains(etat)) {
            throw new ValidationException("Diagnostic inconnu.");
        }
        if (poche < 0 || poche > 15) {
            throw new ValidationException("La poche parodontale doit être comprise entre 0 et 15 mm.");
        }
        etatDentDao.enregistrer(patientId,
                new EtatDent(dent, etat, couper(note, 500), poche, couper(traitement, 40), null, null),
                session.getUtilisateur().getId());
    }

    /** Passe toutes les caries du patient « En traitement ». */
    public int demarrerPlan(long patientId) {
        session.exiger(Permission.SAISIR_ACTES);
        return etatDentDao.changerEtat(patientId, "Carie", "En traitement");
    }

    private static String couper(String s, int max) {
        String v = s == null ? "" : s.strip();
        return v.substring(0, Math.min(max, v.length()));
    }
}
