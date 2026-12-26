package com.dentacare.ui;

import com.dentacare.model.ActeRealise;
import com.dentacare.model.Facture;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.service.PatientService.Dossier;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;

/** Dossier patient en lecture : identité, antécédents, rendez-vous, actes et factures (PAT-3, PAT-4). */
final class DossierDialog extends JDialog {

    DossierDialog(Window parent, Dossier d) {
        super(parent, "Dossier " + d.patient().getNumeroDossier(), ModalityType.APPLICATION_MODAL);
        Patient p = d.patient();

        JPanel entete = new FondPanel(new BorderLayout(0, 4));
        entete.setBorder(new EmptyBorder(20, 24, 8, 24));
        entete.add(new ThemedLabel(p.getNomComplet(), ThemedLabel.Style.TITRE), BorderLayout.NORTH);
        entete.add(new ThemedLabel(p.getNumeroDossier() + "  ·  né(e) le " + Formats.date(p.getDateNaissance())
                + (p.isArchive() ? "  ·  ARCHIVÉ" : ""), ThemedLabel.Style.SOUS_TITRE), BorderLayout.CENTER);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Identité", identite(p));
        onglets.addTab("Rendez-vous (" + d.rendezVous().size() + ")", rendezVous(d));
        onglets.addTab("Actes (" + d.actes().size() + ")", actes(d));
        onglets.addTab("Factures (" + d.factures().size() + ")", factures(d));

        JButton fermer = new JButton("Fermer");
        fermer.addActionListener(e -> dispose());
        JPanel pied = new FondPanel(new FlowLayout(FlowLayout.RIGHT));
        pied.setBorder(new EmptyBorder(4, 24, 16, 24));
        pied.add(fermer);

        JPanel centre = new FondPanel(new BorderLayout());
        centre.setBorder(new EmptyBorder(0, 24, 0, 24));
        centre.add(onglets, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(entete, BorderLayout.NORTH);
        add(centre, BorderLayout.CENTER);
        add(pied, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(780, 560));
        pack();
        setLocationRelativeTo(parent);
    }

    private static JScrollPane identite(Patient p) {
        JTextArea t = new JTextArea(String.join("\n",
                "Téléphone : " + nz(p.getTelephone()),
                "E-mail : " + nz(p.getEmail()),
                "Adresse : " + nz(p.getAdresse()),
                "Dossier créé le : " + Formats.date(p.getDateCreation()),
                "",
                "Antécédents / allergies :",
                nz(p.getAntecedents())));
        t.setEditable(false);
        t.setLineWrap(true);
        t.setWrapStyleWord(true);
        t.setBorder(new EmptyBorder(12, 12, 12, 12));
        return new JScrollPane(t);
    }

    private static JScrollPane rendezVous(Dossier d) {
        DefaultTableModel m = Pages.modele("Date", "Heure", "Dentiste", "Motif", "Statut");
        for (RendezVous r : d.rendezVous()) {
            m.addRow(new Object[]{Formats.date(r.getDateHeure().toLocalDate()), Formats.heure(r.getDateHeure()),
                    r.getDentiste().getNomComplet(), nz(r.getMotif()), r.getStatut().getLibelle()});
        }
        return new JScrollPane(Pages.table(m));
    }

    private static JScrollPane actes(Dossier d) {
        DefaultTableModel m = Pages.modele("Date", "Acte", "Qté", "Montant", "Facturé");
        for (ActeRealise a : d.actes()) {
            m.addRow(new Object[]{Formats.date(a.getDate()), a.getActe().getLibelle(), a.getQuantite(),
                    Formats.montant(a.getMontant()), a.isFacture() ? "Oui" : "Non"});
        }
        return new JScrollPane(Pages.table(m));
    }

    private static JScrollPane factures(Dossier d) {
        DefaultTableModel m = Pages.modele("N°", "Date", "Total", "Reste à payer", "Statut");
        for (Facture f : d.factures()) {
            m.addRow(new Object[]{f.getNumero(), Formats.date(f.getDate()), Formats.montant(f.getTotal()),
                    Formats.montant(f.getReste()), f.getStatut().getLibelle()});
        }
        return new JScrollPane(Pages.table(m));
    }

    private static String nz(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }
}
