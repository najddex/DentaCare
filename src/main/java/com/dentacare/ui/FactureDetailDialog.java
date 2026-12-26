package com.dentacare.ui;

import com.dentacare.model.Facture;
import com.dentacare.model.LigneFacture;
import com.dentacare.model.ModePaiement;
import com.dentacare.model.Paiement;
import com.dentacare.model.StatutFacture;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;
import com.dentacare.service.FinanceService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.math.BigDecimal;

/** Détail d'une facture : lignes, paiements, totaux et enregistrement d'un paiement total ou partiel (FIN-4). */
final class FactureDetailDialog extends JDialog {

    private final FinanceService service;
    private final long factureId;
    private final boolean peutEncaisser;
    private final ThemedLabel titre = new ThemedLabel("", ThemedLabel.Style.TITRE);
    private final ThemedLabel sousTitre = new ThemedLabel("", ThemedLabel.Style.SOUS_TITRE);
    private final ThemedLabel totaux = new ThemedLabel("", ThemedLabel.Style.SECTION);
    private final DefaultTableModel modeleLignes = Pages.modele("Acte", "Qté", "Prix unitaire", "Montant");
    private final DefaultTableModel modelePaiements = Pages.modele("Date", "Mode", "Montant");
    private final JTextField montant = new JTextField(10);
    private final JComboBox<ModePaiement> mode = new JComboBox<>(ModePaiement.values());
    private final JButton payer = Pages.principal("Enregistrer le paiement");
    private final AlertPanel alerte = new AlertPanel(520);
    private final JPanel zonePaiement = new FondPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private boolean modifie;

    FactureDetailDialog(Window parent, FinanceService service, Session session, Facture facture) {
        super(parent, "Facture " + facture.getNumero(), ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.factureId = facture.getId();
        this.peutEncaisser = session.peut(Permission.FACTURER);

        JPanel entete = new FondPanel(new BorderLayout(0, 4));
        entete.add(titre, BorderLayout.NORTH);
        entete.add(sousTitre, BorderLayout.CENTER);

        JPanel tables = new FondPanel(new GridLayout(2, 1, 0, 12));
        tables.add(new JScrollPane(Pages.table(modeleLignes)));
        tables.add(new JScrollPane(Pages.table(modelePaiements)));

        zonePaiement.add(new ThemedLabel("Montant (MAD)", ThemedLabel.Style.LIBELLE_CHAMP));
        montant.setPreferredSize(new Dimension(110, 36));
        zonePaiement.add(montant);
        mode.setPreferredSize(new Dimension(130, 36));
        zonePaiement.add(mode);
        zonePaiement.add(payer);
        zonePaiement.setVisible(peutEncaisser);
        payer.addActionListener(e -> payer());

        JButton fermer = new JButton("Fermer");
        fermer.addActionListener(e -> dispose());
        JPanel pied = new FondPanel(new BorderLayout(0, 8));
        JPanel paiementEtAlerte = new FondPanel(new BorderLayout(0, 6));
        paiementEtAlerte.add(zonePaiement, BorderLayout.NORTH);
        paiementEtAlerte.add(alerte, BorderLayout.CENTER);
        pied.add(totaux, BorderLayout.NORTH);
        pied.add(paiementEtAlerte, BorderLayout.CENTER);
        JPanel fermeture = new FondPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        fermeture.add(fermer);
        pied.add(fermeture, BorderLayout.SOUTH);

        JPanel contenu = new FondPanel(new BorderLayout(0, 12));
        contenu.setBorder(new EmptyBorder(20, 24, 16, 24));
        contenu.add(entete, BorderLayout.NORTH);
        contenu.add(tables, BorderLayout.CENTER);
        contenu.add(pied, BorderLayout.SOUTH);
        setContentPane(contenu);
        setPreferredSize(new Dimension(680, 640));
        pack();
        setLocationRelativeTo(parent);
        afficher(facture);
    }

    boolean isModifie() {
        return modifie;
    }

    private void afficher(Facture f) {
        titre.setText(f.getNumero());
        sousTitre.setText(f.getPatient().getNomComplet() + "  ·  " + Formats.date(f.getDate()) + "  ·  " + f.getStatut().getLibelle());
        modeleLignes.setRowCount(0);
        for (LigneFacture l : f.getLignes()) {
            modeleLignes.addRow(new Object[]{l.getActe().getLibelle(), l.getQuantite(),
                    Formats.montant(l.getPrixUnitaire()), Formats.montant(l.getMontant())});
        }
        modelePaiements.setRowCount(0);
        for (Paiement p : f.getPaiements()) {
            modelePaiements.addRow(new Object[]{Formats.date(p.getDate()), p.getMode().getLibelle(), Formats.montant(p.getMontant())});
        }
        totaux.setText("Total " + Formats.montant(f.getTotal()) + "   ·   Payé " + Formats.montant(f.getTotalPaye())
                + "   ·   Reste " + Formats.montant(f.getReste()));
        boolean solde = f.getStatut() == StatutFacture.PAYEE;
        zonePaiement.setVisible(peutEncaisser && !solde);
        if (!solde) {
            montant.setText(f.getReste().setScale(2).toPlainString());
        }
    }

    private void payer() {
        alerte.masquer();
        BigDecimal m;
        try {
            m = Formats.lireMontant(montant.getText(), "Le montant");
        } catch (RuntimeException e) {
            alerte.afficher(e.getMessage());
            return;
        }
        ModePaiement md = (ModePaiement) mode.getSelectedItem();
        payer.setEnabled(false);
        UiTask.executer(() -> {
            service.enregistrerPaiement(factureId, m, md);
            return service.facture(factureId);
        }, f -> {
            payer.setEnabled(true);
            modifie = true;
            afficher(f);
        }, t -> {
            payer.setEnabled(true);
            alerte.afficher(UiTask.message(t));
        });
    }
}
