package com.dentacare.ui;

import com.dentacare.exception.ValidationException;
import com.dentacare.model.Acte;
import com.dentacare.model.ActeRealise;
import com.dentacare.model.Patient;
import com.dentacare.service.FinanceService;
import com.dentacare.service.FinanceService.LigneSaisie;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/** Nouvelle facture : soit à partir des actes réalisés non facturés, soit en lignes libres du catalogue (FIN-3). */
final class FactureDialog extends FormDialog {

    private final FinanceService service;
    private final JComboBox<Patient> patient;
    private final JTabbedPane onglets = new JTabbedPane();

    private final DefaultTableModel modeleActes = Pages.modele("Date", "Acte", "Qté", "Montant");
    private final JTable tableActes = Pages.table(modeleActes);
    private List<ActeRealise> actesDispo = new ArrayList<>();

    private final DefaultTableModel modeleLignes = Pages.modele("Acte", "Qté", "Prix unitaire", "Montant");
    private final JTable tableLignes = Pages.table(modeleLignes);
    private final List<LigneSaisie> lignes = new ArrayList<>();
    private final List<Acte> actesLignes = new ArrayList<>();
    private final JComboBox<Acte> catalogue;
    private final JSpinner quantite = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));

    FactureDialog(Window parent, FinanceService service, List<Patient> patients, List<Acte> actes) {
        super(parent, "Nouvelle facture", "Créer la facture");
        this.service = service;
        patient = new JComboBox<>(patients.toArray(new Patient[0]));
        catalogue = new JComboBox<>(actes.toArray(new Acte[0]));

        tableActes.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        tableActes.setRowHeight(32);
        tableLignes.setRowHeight(32);
        onglets.addTab("Actes réalisés à facturer", new javax.swing.JScrollPane(tableActes));
        onglets.addTab("Lignes libres (catalogue)", ongletLignes());
        onglets.setPreferredSize(new Dimension(520, 280));

        ajouter("PATIENT", patient);
        ajouter("CONTENU DE LA FACTURE", onglets);
        patient.addActionListener(e -> chargerActes());
        construire(580);
        chargerActes();
    }

    private JPanel ongletLignes() {
        JButton ajouter = new JButton("Ajouter");
        ajouter.addActionListener(e -> {
            Acte a = (Acte) catalogue.getSelectedItem();
            if (a != null) {
                int q = (Integer) quantite.getValue();
                lignes.add(new LigneSaisie(a.getId(), q));
                actesLignes.add(a);
                modeleLignes.addRow(new Object[]{a.getLibelle(), q, Formats.montant(a.getPrix()),
                        Formats.montant(a.getPrix().multiply(java.math.BigDecimal.valueOf(q)))});
            }
        });
        JButton retirer = new JButton("Retirer");
        retirer.addActionListener(e -> {
            int l = tableLignes.getSelectedRow();
            if (l >= 0) {
                lignes.remove(l);
                actesLignes.remove(l);
                modeleLignes.removeRow(l);
            }
        });
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        catalogue.setPreferredSize(new Dimension(230, 34));
        haut.add(catalogue);
        haut.add(quantite);
        haut.add(ajouter);
        haut.add(retirer);
        JPanel p = new JPanel(new BorderLayout());
        p.add(haut, BorderLayout.NORTH);
        p.add(new javax.swing.JScrollPane(tableLignes), BorderLayout.CENTER);
        return p;
    }

    private void chargerActes() {
        Patient p = (Patient) patient.getSelectedItem();
        modeleActes.setRowCount(0);
        actesDispo = new ArrayList<>();
        if (p == null) {
            return;
        }
        UiTask.executer(() -> service.actesAFacturer(p.getId()), liste -> {
            if (p != patient.getSelectedItem()) {
                return; // la sélection a changé entre-temps
            }
            actesDispo = liste;
            modeleActes.setRowCount(0);
            for (ActeRealise a : liste) {
                modeleActes.addRow(new Object[]{Formats.date(a.getDate()), a.getActe().getLibelle(), a.getQuantite(),
                        Formats.montant(a.getMontant())});
            }
            if (!liste.isEmpty()) {
                tableActes.selectAll();
            }
        }, this::echec);
    }

    @Override
    void soumettre() {
        Patient p = (Patient) patient.getSelectedItem();
        if (p == null) {
            throw new ValidationException("Choisissez un patient.");
        }
        if (onglets.getSelectedIndex() == 0) {
            List<Long> ids = new ArrayList<>();
            for (int l : tableActes.getSelectedRows()) {
                ids.add(actesDispo.get(l).getId());
            }
            executer(() -> service.facturerActesRealises(p.getId(), ids));
        } else {
            List<LigneSaisie> copie = new ArrayList<>(lignes);
            executer(() -> service.creerFacture(p.getId(), copie));
        }
    }

    boolean isEnregistre() {
        return isValide();
    }
}
