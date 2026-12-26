package com.dentacare.service;

import com.dentacare.dao.ActeDao;
import com.dentacare.dao.ActeRealiseDao;
import com.dentacare.dao.FactureDao;
import com.dentacare.dao.PaiementDao;
import com.dentacare.dao.PatientDao;
import com.dentacare.exception.DaoException;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.Acte;
import com.dentacare.model.ActeRealise;
import com.dentacare.model.Facture;
import com.dentacare.model.LigneFacture;
import com.dentacare.model.ModePaiement;
import com.dentacare.model.Paiement;
import com.dentacare.model.Patient;
import com.dentacare.model.StatutFacture;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Module Finance : catalogue, facturation, paiements, impayés (FIN-1, FIN-3 à FIN-5, RG6 à RG11). */
public class FinanceService {

    private static final BigDecimal PRIX_MAX = new BigDecimal("1000000");

    /** Ligne saisie à l'écran : un acte du catalogue et une quantité. */
    public record LigneSaisie(long acteId, int quantite) {
    }

    private final FactureDao factureDao;
    private final PaiementDao paiementDao;
    private final ActeDao acteDao;
    private final ActeRealiseDao acteRealiseDao;
    private final PatientDao patientDao;
    private final Session session;
    private final Clock horloge;

    public FinanceService(FactureDao factureDao, PaiementDao paiementDao, ActeDao acteDao,
                          ActeRealiseDao acteRealiseDao, PatientDao patientDao, Session session) {
        this(factureDao, paiementDao, acteDao, acteRealiseDao, patientDao, session, Clock.systemDefaultZone());
    }

    public FinanceService(FactureDao factureDao, PaiementDao paiementDao, ActeDao acteDao,
                          ActeRealiseDao acteRealiseDao, PatientDao patientDao, Session session, Clock horloge) {
        this.factureDao = factureDao;
        this.paiementDao = paiementDao;
        this.acteDao = acteDao;
        this.acteRealiseDao = acteRealiseDao;
        this.patientDao = patientDao;
        this.session = session;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------------ catalogue (FIN-1, RG10)

    public List<Acte> catalogue() {
        return acteDao.findAll();
    }

    public Acte creerActe(String libelle, BigDecimal prix) {
        session.exiger(Permission.GERER_CATALOGUE);
        Acte a = new Acte(verifierLibelle(libelle), verifierPrix(prix));
        try {
            return acteDao.save(a);
        } catch (DaoException e) {
            throw new ValidationException("Un acte portant ce libellé existe déjà.");
        }
    }

    /** Modifier un tarif n'affecte jamais les factures existantes : leur prix est figé (RG6). */
    public void modifierActe(long id, String libelle, BigDecimal prix) {
        session.exiger(Permission.GERER_CATALOGUE);
        Acte a = acteDao.findById(id).orElseThrow(() -> new ValidationException("Acte introuvable."));
        a.setLibelle(verifierLibelle(libelle));
        a.setPrix(verifierPrix(prix));
        try {
            acteDao.update(a);
        } catch (DaoException e) {
            throw new ValidationException("Un acte portant ce libellé existe déjà.");
        }
    }

    public void supprimerActe(long id) {
        session.exiger(Permission.GERER_CATALOGUE);
        try {
            acteDao.delete(id);
        } catch (DaoException e) {
            throw new ValidationException("Cet acte est déjà utilisé dans des factures ou des actes réalisés : il ne peut pas être supprimé.");
        }
    }

    // ------------------------------------------------------------------ facturation (FIN-3)

    /** Actes réalisés du patient qui n'ont pas encore été facturés. */
    public List<ActeRealise> actesAFacturer(long patientId) {
        session.exiger(Permission.FACTURER);
        return acteRealiseDao.findNonFactures(patientId);
    }

    public List<Patient> patients() {
        session.exiger(Permission.FACTURER);
        return patientDao.rechercher("", false);
    }

    /** Facture libre : lignes choisies dans le catalogue, prix copiés du catalogue (RG6). */
    public Facture creerFacture(long patientId, List<LigneSaisie> lignes) {
        session.exiger(Permission.FACTURER);
        Facture f = nouvelleFacture(patientId);
        if (lignes == null || lignes.isEmpty()) {
            throw new ValidationException("Ajoutez au moins une ligne à la facture.");
        }
        for (LigneSaisie s : lignes) {
            if (s.quantite() < 1 || s.quantite() > 99) {
                throw new ValidationException("La quantité doit être comprise entre 1 et 99.");
            }
            Acte acte = acteDao.findById(s.acteId()).orElseThrow(() -> new ValidationException("Acte introuvable."));
            LigneFacture l = new LigneFacture();
            l.setActe(acte);
            l.setQuantite(s.quantite());
            l.setPrixUnitaire(acte.getPrix());
            f.ajouterLigne(l);
        }
        verifierTotal(f);
        return factureDao.creer(f, List.of());
    }

    /** Facture les actes réalisés choisis : prix et quantités viennent de la saisie du dentiste. */
    public Facture facturerActesRealises(long patientId, List<Long> acteRealiseIds) {
        session.exiger(Permission.FACTURER);
        Facture f = nouvelleFacture(patientId);
        if (acteRealiseIds == null || acteRealiseIds.isEmpty()) {
            throw new ValidationException("Sélectionnez au moins un acte à facturer.");
        }
        List<ActeRealise> disponibles = acteRealiseDao.findNonFactures(patientId);
        for (Long id : acteRealiseIds) {
            ActeRealise ar = disponibles.stream().filter(x -> x.getId() == id).findFirst()
                    .orElseThrow(() -> new ValidationException("Un des actes sélectionnés est déjà facturé."));
            LigneFacture l = new LigneFacture();
            l.setActe(ar.getActe());
            l.setQuantite(ar.getQuantite());
            l.setPrixUnitaire(ar.getPrixUnitaire());
            f.ajouterLigne(l);
        }
        verifierTotal(f);
        return factureDao.creer(f, new ArrayList<>(acteRealiseIds));
    }

    private Facture nouvelleFacture(long patientId) {
        Patient p = patientDao.findById(patientId).orElseThrow(() -> new ValidationException("Patient introuvable."));
        if (p.isArchive()) {
            throw new ValidationException("Ce patient est archivé : aucune nouvelle facture ne peut être créée.");
        }
        Facture f = new Facture();
        f.setPatient(p);
        f.setDate(LocalDate.now(horloge));
        f.setStatut(StatutFacture.IMPAYEE);
        return f;
    }

    private static void verifierTotal(Facture f) {
        if (f.getTotal().signum() <= 0) {
            throw new ValidationException("Le total de la facture doit être supérieur à 0.");
        }
    }

    // ------------------------------------------------------------------ paiements (FIN-4, RG7, RG8)

    public Paiement enregistrerPaiement(long factureId, BigDecimal montant, ModePaiement mode) {
        session.exiger(Permission.FACTURER);
        Facture f = factureDao.findById(factureId).orElseThrow(() -> new ValidationException("Facture introuvable."));
        if (mode == null) {
            throw new ValidationException("Choisissez le mode de paiement.");
        }
        if (montant == null) {
            throw new ValidationException("Saisissez le montant du paiement.");
        }
        BigDecimal m = montant.setScale(2, RoundingMode.HALF_UP);
        if (m.signum() <= 0) {
            throw new ValidationException("Le montant doit être supérieur à 0.");
        }
        BigDecimal reste = f.getReste();
        if (m.compareTo(reste) > 0) {
            throw new ValidationException("Le montant dépasse le reste à payer (" + reste.setScale(2, RoundingMode.HALF_UP)
                    + " MAD) (RG7).");
        }
        Paiement p = new Paiement();
        p.setFactureId(f.getId());
        p.setDate(LocalDate.now(horloge));
        p.setMontant(m);
        p.setMode(mode);
        StatutFacture statut = m.compareTo(reste) == 0 ? StatutFacture.PAYEE : StatutFacture.PARTIELLE;
        return paiementDao.enregistrer(p, statut);
    }

    /** RG9 : une facture qui a au moins un paiement ne peut pas être supprimée. */
    public void supprimerFacture(long factureId) {
        session.exiger(Permission.FACTURER);
        Facture f = factureDao.findById(factureId).orElseThrow(() -> new ValidationException("Facture introuvable."));
        if (!f.getPaiements().isEmpty()) {
            throw new ValidationException("Cette facture a déjà reçu un paiement : elle ne peut pas être supprimée (RG9).");
        }
        factureDao.delete(factureId);
    }

    // ------------------------------------------------------------------ consultation (FIN-5)

    public List<Facture> factures() {
        session.exiger(Permission.FACTURER);
        return factureDao.findAll();
    }

    public Facture facture(long id) {
        if (!session.peut(Permission.FACTURER) && !session.peut(Permission.SUIVRE_IMPAYES)) {
            session.exiger(Permission.FACTURER);
        }
        return factureDao.findById(id).orElseThrow(() -> new ValidationException("Facture introuvable."));
    }

    public List<Facture> impayes() {
        session.exiger(Permission.SUIVRE_IMPAYES);
        return factureDao.findImpayees();
    }

    public BigDecimal totalImpayes() {
        return impayes().stream().map(Facture::getReste).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ------------------------------------------------------------------ validations

    private static String verifierLibelle(String libelle) {
        String l = libelle == null ? "" : libelle.trim();
        if (l.isEmpty()) {
            throw new ValidationException("Le libellé de l'acte est obligatoire.");
        }
        if (l.length() > 120) {
            throw new ValidationException("Le libellé est trop long (120 caractères maximum).");
        }
        return l;
    }

    private static BigDecimal verifierPrix(BigDecimal prix) {
        if (prix == null) {
            throw new ValidationException("Le prix est obligatoire.");
        }
        BigDecimal p = prix.setScale(2, RoundingMode.HALF_UP);
        if (p.signum() < 0 || p.compareTo(PRIX_MAX) > 0) {
            throw new ValidationException("Le prix doit être compris entre 0 et 1 000 000 MAD.");
        }
        return p;
    }
}
