package com.dentacare.ui;

import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.Utilisateur;
import com.dentacare.service.AgendaService;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Planification ou modification d'un rendez-vous (RDV-1, RDV-3). Les conflits sont signalés dans la fenêtre (RDV-2). */
final class RdvDialog extends FormDialog {

    private static final Integer[] DUREES = {15, 30, 45, 60, 90, 120};

    private final AgendaService service;
    private final RendezVous existant;
    private final JComboBox<Patient> patient;
    private final JComboBox<Utilisateur> dentiste;
    private final JTextField date = new JTextField();
    private final JComboBox<String> heure = new JComboBox<>();
    private final JComboBox<Integer> duree = new JComboBox<>(DUREES);
    private final JTextField motif = new JTextField();

    RdvDialog(Window parent, AgendaService service, List<Patient> patients, List<Utilisateur> dentistes,
              RendezVous existant, LocalDate jourParDefaut, Utilisateur dentisteParDefaut) {
        super(parent, existant == null ? "Nouveau rendez-vous" : "Modifier le rendez-vous",
                existant == null ? "Planifier" : "Enregistrer");
        this.service = service;
        this.existant = existant;
        patient = new JComboBox<>(patients.toArray(new Patient[0]));
        dentiste = new JComboBox<>(dentistes.toArray(new Utilisateur[0]));
        for (LocalTime t = AgendaService.OUVERTURE; t.isBefore(AgendaService.FERMETURE); t = t.plusMinutes(15)) {
            heure.addItem(t.format(Formats.HEURE));
        }
        date.putClientProperty("JTextField.placeholderText", "jj/mm/aaaa");
        motif.putClientProperty("JTextField.placeholderText", "ex. Détartrage, douleur molaire…");
        ajouter("Patient", patient);
        ajouter("Dentiste", dentiste);
        ajouter("Date (JJ/MM/AAAA)", date);
        ajouter("Heure", heure);
        ajouter("Durée (minutes)", duree);
        ajouter("Motif", motif);

        if (existant != null) {
            selectionner(patient, existant.getPatient().getId());
            selectionner(dentiste, existant.getDentiste().getId());
            date.setText(Formats.date(existant.getDateHeure().toLocalDate()));
            heure.setSelectedItem(existant.getDateHeure().toLocalTime().format(Formats.HEURE));
            duree.setSelectedItem(existant.getDureeMinutes());
            motif.setText(existant.getMotif());
        } else {
            date.setText(Formats.date(jourParDefaut));
            duree.setSelectedItem(30);
            if (dentisteParDefaut != null) {
                selectionner(dentiste, dentisteParDefaut.getId());
            }
        }
        construire(460);
    }

    private static <T> void selectionner(JComboBox<T> combo, long id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            T o = combo.getItemAt(i);
            long oid = o instanceof Patient p ? p.getId() : ((Utilisateur) o).getId();
            if (oid == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    @Override
    void soumettre() {
        Patient p = (Patient) patient.getSelectedItem();
        Utilisateur d = (Utilisateur) dentiste.getSelectedItem();
        if (p == null) {
            throw new com.dentacare.exception.ValidationException("Choisissez un patient.");
        }
        if (d == null) {
            throw new com.dentacare.exception.ValidationException("Aucun dentiste actif : créez un compte Dentiste.");
        }
        LocalDateTime quand = LocalDateTime.of(Formats.lireDate(date.getText(), "La date"),
                Formats.lireHeure((String) heure.getSelectedItem()));
        int minutes = (Integer) duree.getSelectedItem();
        String m = motif.getText();
        if (existant == null) {
            executer(() -> service.planifier(p.getId(), d.getId(), quand, minutes, m));
        } else {
            executer(() -> service.modifier(existant.getId(), p.getId(), d.getId(), quand, minutes, m));
        }
    }

    boolean isEnregistre() {
        return isValide();
    }
}
