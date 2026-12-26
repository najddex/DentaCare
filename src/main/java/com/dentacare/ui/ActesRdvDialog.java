package com.dentacare.ui;

import com.dentacare.model.Acte;
import com.dentacare.model.ActeRealise;
import com.dentacare.model.RendezVous;
import com.dentacare.service.AgendaService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/** Saisie des actes réalisés pendant un rendez-vous par le dentiste (FIN-2). */
final class ActesRdvDialog extends JDialog {

    private final AgendaService service;
    private final RendezVous rdv;
    private final DefaultTableModel modele = Pages.modele("Acte", "Qté", "Prix unitaire", "Montant", "Facturé");
    private final JTable table = Pages.table(modele);
    private final JComboBox<Acte> actes;
    private final JSpinner quantite = new JSpinner(new SpinnerNumberModel(1, 1, 32, 1));
    private final JButton supprimer = new JButton("Supprimer l'acte");
    private List<ActeRealise> donnees = new ArrayList<>();

    ActesRdvDialog(Window parent, AgendaService service, RendezVous rdv, List<Acte> catalogue) {
        super(parent, "Actes réalisés — " + rdv.getPatient().getNomComplet(), ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.rdv = rdv;
        actes = new JComboBox<>(catalogue.toArray(new Acte[0]));

        JButton ajouter = Pages.principal("Ajouter");
        ajouter.addActionListener(e -> ajouter());
        supprimer.addActionListener(e -> supprimer());
        supprimer.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(e -> supprimer.setEnabled(selection() != null));

        JPanel saisie = new FondPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        saisie.add(new ThemedLabel("Acte", ThemedLabel.Style.LIBELLE_CHAMP));
        actes.setPreferredSize(new Dimension(280, 36));
        saisie.add(actes);
        saisie.add(new ThemedLabel("Qté", ThemedLabel.Style.LIBELLE_CHAMP));
        saisie.add(quantite);
        saisie.add(ajouter);

        JButton fermer = new JButton("Fermer");
        fermer.addActionListener(e -> dispose());
        JPanel pied = new FondPanel(new BorderLayout());
        pied.add(supprimer, BorderLayout.WEST);
        pied.add(fermer, BorderLayout.EAST);

        JPanel contenu = new FondPanel(new BorderLayout(0, 12));
        contenu.setBorder(new EmptyBorder(20, 24, 16, 24));
        contenu.add(new ThemedLabel(rdv.getPatient().getNomComplet() + "  ·  " + Formats.dateHeure(rdv.getDateHeure()),
                ThemedLabel.Style.SOUS_TITRE), BorderLayout.NORTH);
        JPanel milieu = new FondPanel(new BorderLayout(0, 12));
        milieu.add(saisie, BorderLayout.NORTH);
        milieu.add(Pages.carte(table), BorderLayout.CENTER);
        contenu.add(milieu, BorderLayout.CENTER);
        contenu.add(pied, BorderLayout.SOUTH);
        setContentPane(contenu);
        setPreferredSize(new Dimension(760, 460));
        pack();
        setLocationRelativeTo(parent);
        charger();
    }

    private void charger() {
        UiTask.executer(() -> service.actesDuRendezVous(rdv.getId()), liste -> {
            donnees = liste;
            modele.setRowCount(0);
            for (ActeRealise a : liste) {
                modele.addRow(new Object[]{a.getActe().getLibelle(), a.getQuantite(), Formats.montant(a.getPrixUnitaire()),
                        Formats.montant(a.getMontant()), a.isFacture() ? "Oui" : "Non"});
            }
        }, t -> Pages.erreur(this, t));
    }

    private ActeRealise selection() {
        int l = table.getSelectedRow();
        return l >= 0 && l < donnees.size() ? donnees.get(l) : null;
    }

    private void ajouter() {
        Acte a = (Acte) actes.getSelectedItem();
        if (a == null) {
            return;
        }
        int q = (Integer) quantite.getValue();
        UiTask.executer(() -> service.saisirActe(rdv.getId(), a.getId(), q), r -> charger(), t -> Pages.erreur(this, t));
    }

    private void supprimer() {
        ActeRealise a = selection();
        if (a == null) {
            return;
        }
        UiTask.executer(() -> {
            service.supprimerActe(a.getId());
            return Boolean.TRUE;
        }, r -> charger(), t -> Pages.erreur(this, t));
    }
}
