package com.dentacare.service;

import com.dentacare.dao.ActeDao;
import com.dentacare.dao.ActeRealiseDao;
import com.dentacare.dao.FactureDao;
import com.dentacare.dao.PaiementDao;
import com.dentacare.dao.PatientDao;
import com.dentacare.dao.RendezVousDao;
import com.dentacare.model.Acte;
import com.dentacare.model.ActeRealise;
import com.dentacare.model.Facture;
import com.dentacare.model.Paiement;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutFacture;
import com.dentacare.model.StatutRdv;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;

/** Faux DAO en mémoire pour tester les services sans base de données. */
final class InMemoryDaos {

    private InMemoryDaos() {
    }

    abstract static class Base<T> {
        final Map<Long, T> donnees = new TreeMap<>();
        long sequence;

        abstract long id(T t);

        abstract void id(T t, long id);

        public T save(T t) {
            id(t, ++sequence);
            donnees.put(id(t), t);
            return t;
        }

        public Optional<T> findById(Long id) {
            return Optional.ofNullable(donnees.get(id));
        }

        public List<T> findAll() {
            return new ArrayList<>(donnees.values());
        }

        public void update(T t) {
            donnees.put(id(t), t);
        }

        public void delete(Long id) {
            donnees.remove(id);
        }

        List<T> filtre(Predicate<T> p) {
            return donnees.values().stream().filter(p).toList();
        }
    }

    static class Patients extends Base<Patient> implements PatientDao {
        long id(Patient p) { return p.getId(); }
        void id(Patient p, long id) { p.setId(id); p.setNumeroDossier(String.format("DOS-%06d", id)); }

        public List<Patient> rechercher(String t) { return rechercher(t, false); }

        public List<Patient> rechercher(String t, boolean archives) {
            String q = t == null ? "" : t.toLowerCase();
            return filtre(p -> (archives || !p.isArchive())
                    && (q.isEmpty() || p.getNomComplet().toLowerCase().contains(q)));
        }
    }

    static class Rdvs extends Base<RendezVous> implements RendezVousDao {
        long id(RendezVous r) { return r.getId(); }
        void id(RendezVous r, long id) { r.setId(id); }

        public List<RendezVous> findByDate(LocalDate d) { return findEntre(d, d.plusDays(1)); }

        public List<RendezVous> findEntre(LocalDate a, LocalDate b) {
            return filtre(r -> !r.getDateHeure().toLocalDate().isBefore(a) && r.getDateHeure().toLocalDate().isBefore(b));
        }

        public List<RendezVous> findByPatient(long id) { return filtre(r -> r.getPatient().getId() == id); }

        public boolean existeConflit(RendezVous rdv) {
            return donnees.values().stream().anyMatch(rdv::chevauche);
        }
    }

    static class Actes extends Base<Acte> implements ActeDao {
        long id(Acte a) { return a.getId(); }
        void id(Acte a, long id) { a.setId(id); }
    }

    static class ActesRealises extends Base<ActeRealise> implements ActeRealiseDao {
        long id(ActeRealise a) { return a.getId(); }
        void id(ActeRealise a, long id) { a.setId(id); }
        public List<ActeRealise> findByPatient(long id) { return filtre(a -> a.getPatient().getId() == id); }
        public List<ActeRealise> findNonFactures(long id) { return filtre(a -> a.getPatient().getId() == id && !a.isFacture()); }
        public List<ActeRealise> findByRdv(long id) { return filtre(a -> a.getRdvId() == id); }
    }

    static class Factures extends Base<Facture> implements FactureDao {
        final ActesRealises actesRealises;

        Factures(ActesRealises ar) { this.actesRealises = ar; }

        long id(Facture f) { return f.getId(); }
        void id(Facture f, long id) { f.setId(id); f.setNumero(String.format("FAC-%06d", id)); }

        public List<Facture> findImpayees() { return filtre(f -> f.getStatut() != StatutFacture.PAYEE); }
        public List<Facture> findByPatient(long id) { return filtre(f -> f.getPatient().getId() == id); }

        public Facture creer(Facture f, List<Long> ids) {
            save(f);
            ids.forEach(i -> actesRealises.donnees.get(i).setFactureId(f.getId()));
            return f;
        }

        public void updateStatut(long id, StatutFacture s) { donnees.get(id).setStatut(s); }

        @Override
        public void delete(Long id) {
            actesRealises.donnees.values().stream().filter(a -> a.getFactureId() == id).forEach(a -> a.setFactureId(0));
            super.delete(id);
        }
    }

    static class Paiements extends Base<Paiement> implements PaiementDao {
        final Factures factures;

        Paiements(Factures f) { this.factures = f; }

        long id(Paiement p) { return p.getId(); }
        void id(Paiement p, long id) { p.setId(id); }
        public List<Paiement> findByFacture(long id) { return filtre(p -> p.getFactureId() == id); }

        public Paiement enregistrer(Paiement p, StatutFacture s) {
            save(p);
            factures.donnees.get(p.getFactureId()).ajouterPaiement(p);
            factures.donnees.get(p.getFactureId()).setStatut(s);
            return p;
        }
    }
}
