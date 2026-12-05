package com.dentacare.ui;

import com.dentacare.model.Patient;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;
import com.dentacare.service.PatientService;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/** Écran Patients : recherche, création, modification, dossier, archivage (PAT-1 à PAT-5). */
final class PatientPanel extends FondPanel {

    private final PatientService service;
    private final Session session;
    private final DefaultTableModel modele = Pages.modele("N° dossier", "Nom", "Prénom", "Naissance", "Téléphone", "Statut");
    private final JTable table = Pages.table(modele);
    private final JTextField recherche = new JTextField(22);
    private final JCheckBox archives = new JCheckBox("Afficher les archivés");
    private final JButton modifier = new JButton("Modifier");
    private final JButton dossier = new JButton("Dossier");
    private final JButton archiver = new JButton("Archiver");
    private List<Patient> donnees = new ArrayList<>();
    private final Timer minuteur = new Timer(300, e -> charger());

    PatientPanel(PatientService service, Session session) {
        super(new BorderLayout(0, 20));
        this.service = service;
        this.session = session;

        JButton nouveau = Pages.principal("+ Nouveau patient");
        nouveau.addActionListener(e -> nouveauPatient());
        modifier.addActionListener(e -> modifierPatient());
        dossier.addActionListener(e -> ouvrirDossier());
        archiver.addActionListener(e -> basculerArchive());
        dossier.setVisible(session.peut(Permission.CONSULTER_DOSSIER));
        archiver.setVisible(session.peut(Permission.ARCHIVER_PATIENT));

        add(Pages.entete("Patients", "Dossiers du cabinet",
                Pages.rangee(dossier, archiver, modifier, nouveau)), BorderLayout.NORTH);

        JPanel barre = new JPanel(new BorderLayout(12, 0));
        barre.setOpaque(false);
        recherche.putClientProperty("JTextField.placeholderText", "Rechercher : nom, prénom, téléphone, n° de dossier");
        recherche.setPreferredSize(new Dimension(340, 38));
        barre.add(recherche, BorderLayout.WEST);
        archives.setOpaque(false);
        barre.add(archives, BorderLayout.CENTER);

        JPanel centre = new JPanel(new BorderLayout(0, 12));
        centre.setOpaque(false);
        centre.add(barre, BorderLayout.NORTH);
        centre.add(Pages.carte(table), BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);

        Pages.colorer(table, 5, v -> "Archivé".equals(v) ? Theme.AVERTISSEMENT : Theme.SUCCES);
        minuteur.setRepeats(false);
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                minuteur.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                minuteur.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                minuteur.restart();
            }
        });
        archives.addActionListener(e -> charger());
        table.getSelectionModel().addListSelectionListener(e -> actualiserBoutons());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && selection() != null) {
                    if (session.peut(Permission.CONSULTER_DOSSIER)) {
                        ouvrirDossier();
                    } else {
                        modifierPatient();
                    }
                }
            }
        });
        actualiserBoutons();
        charger();
    }

    private void charger() {
        String texte = recherche.getText();
        boolean inclure = archives.isSelected();
        UiTask.executer(() -> service.rechercher(texte, inclure), liste -> {
            donnees = liste;
            modele.setRowCount(0);
            for (Patient p : liste) {
                modele.addRow(new Object[]{p.getNumeroDossier(), p.getNom(), p.getPrenom(),
                        Formats.date(p.getDateNaissance()), p.getTelephone() == null ? "" : p.getTelephone(),
                        p.isArchive() ? "Archivé" : "Actif"});
            }
            actualiserBoutons();
        }, t -> Pages.erreur(this, t));
    }

    private Patient selection() {
        int l = table.getSelectedRow();
        return l >= 0 && l < donnees.size() ? donnees.get(table.convertRowIndexToModel(l)) : null;
    }

    private void actualiserBoutons() {
        Patient p = selection();
        modifier.setEnabled(p != null);
        dossier.setEnabled(p != null);
        archiver.setEnabled(p != null);
        archiver.setText(p != null && p.isArchive() ? "Restaurer" : "Archiver");
    }

    private void nouveauPatient() {
        PatientDialog d = new PatientDialog(SwingUtilities.getWindowAncestor(this), service, null);
        d.setVisible(true);
        if (d.isEnregistre()) {
            charger();
        }
    }

    private void modifierPatient() {
        Patient p = selection();
        if (p == null) {
            return;
        }
        PatientDialog d = new PatientDialog(SwingUtilities.getWindowAncestor(this), service, p);
        d.setVisible(true);
        if (d.isEnregistre()) {
            charger();
        }
    }

    private void ouvrirDossier() {
        Patient p = selection();
        if (p == null || !session.peut(Permission.CONSULTER_DOSSIER)) {
            return;
        }
        UiTask.executer(() -> service.dossier(p.getId()),
                dossierComplet -> new DossierDialog(SwingUtilities.getWindowAncestor(this), dossierComplet).setVisible(true),
                t -> Pages.erreur(this, t));
    }

    private void basculerArchive() {
        Patient p = selection();
        if (p == null) {
            return;
        }
        boolean archiverMaintenant = !p.isArchive();
        if (archiverMaintenant && !Pages.confirmer(this, "Archiver le dossier de " + p.getNomComplet()
                + " ? Il n'apparaîtra plus dans les listes et ne pourra plus recevoir de rendez-vous.", "Archiver")) {
            return;
        }
        UiTask.executer(() -> {
            if (archiverMaintenant) {
                service.archiver(p.getId());
            } else {
                service.restaurer(p.getId());
            }
            return Boolean.TRUE;
        }, ok -> charger(), t -> Pages.erreur(this, t));
    }
}
