package com.dentacare.ui;

import com.dentacare.model.Acte;
import com.dentacare.model.Facture;
import com.dentacare.model.Patient;
import com.dentacare.model.StatutFacture;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;
import com.dentacare.service.FinanceService;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Écran Finance : factures, impayés, catalogue d'actes (FIN-1, FIN-3 à FIN-5). */
final class FinancePanel extends FondPanel {

    private static final String[] COLONNES = {"N°", "Date", "Patient", "Total", "Payé", "Reste", "Statut"};

    private final FinanceService service;
    private final Session session;

    private final DefaultTableModel modeleFactures = Pages.modele(COLONNES);
    private final JTable tableFactures = Pages.table(modeleFactures, "Aucune facture. Cliquez sur « + Nouvelle facture ».");
    private List<Facture> factures = new ArrayList<>();

    private final DefaultTableModel modeleImpayes = Pages.modele(COLONNES);
    private final JTable tableImpayes = Pages.table(modeleImpayes, "Aucun impayé : toutes les factures sont réglées.");
    private List<Facture> impayes = new ArrayList<>();
    private final ThemedLabel totalImpayes = new ThemedLabel("", ThemedLabel.Style.SECTION);

    private final DefaultTableModel modeleCatalogue = Pages.modele("Acte", "Prix");
    private final JTable tableCatalogue = Pages.table(modeleCatalogue, "Catalogue vide.");
    private List<Acte> catalogue = new ArrayList<>();

    private final JButton detail = new JButton("Détail / paiement");
    private final JButton supprimer = new JButton("Supprimer");
    private final JButton modifierActe = new JButton("Modifier");
    private final JButton supprimerActe = new JButton("Supprimer");

    FinancePanel(FinanceService service, Session session) {
        super(new BorderLayout(0, 16));
        this.service = service;
        this.session = session;
        add(Pages.entete("Finance", "Facturation, paiements, impayés et tarifs", null), BorderLayout.NORTH);

        JTabbedPane onglets = new JTabbedPane();
        if (session.peut(Permission.FACTURER)) {
            onglets.addTab("Factures", ongletFactures());
        }
        if (session.peut(Permission.SUIVRE_IMPAYES)) {
            onglets.addTab("Impayés", ongletImpayes());
        }
        onglets.addTab("Catalogue d'actes", ongletCatalogue());
        add(onglets, BorderLayout.CENTER);
        tout();
    }

    private void tout() {
        if (session.peut(Permission.FACTURER)) {
            chargerFactures();
        }
        if (session.peut(Permission.SUIVRE_IMPAYES)) {
            chargerImpayes();
        }
        chargerCatalogue();
    }

    // ------------------------------------------------------------------ factures

    private JPanel ongletFactures() {
        JButton nouvelle = Pages.principal("+ Nouvelle facture");
        nouvelle.addActionListener(e -> nouvelleFacture());
        detail.addActionListener(e -> ouvrirDetail(factureSelectionnee(tableFactures, factures)));
        supprimer.addActionListener(e -> supprimerFacture());
        detail.setEnabled(false);
        supprimer.setEnabled(false);
        tableFactures.getSelectionModel().addListSelectionListener(e -> {
            boolean s = factureSelectionnee(tableFactures, factures) != null;
            detail.setEnabled(s);
            supprimer.setEnabled(s);
        });
        Pages.colorer(tableFactures, 6, FinancePanel::couleurStatut);
        for (int c = 3; c <= 5; c++) {
            Pages.alignerADroite(tableFactures, c);
        }
        return onglet(Pages.rangee(supprimer, detail, nouvelle), Pages.carte(tableFactures));
    }

    private JPanel ongletImpayes() {
        JButton voir = new JButton("Détail / paiement");
        voir.setEnabled(false);
        voir.addActionListener(e -> ouvrirDetail(factureSelectionnee(tableImpayes, impayes)));
        tableImpayes.getSelectionModel().addListSelectionListener(e ->
                voir.setEnabled(factureSelectionnee(tableImpayes, impayes) != null));
        Pages.colorer(tableImpayes, 6, FinancePanel::couleurStatut);
        for (int c = 3; c <= 5; c++) {
            Pages.alignerADroite(tableImpayes, c);
        }
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(totalImpayes, BorderLayout.WEST);
        haut.add(voir, BorderLayout.EAST);
        return onglet(haut, Pages.carte(tableImpayes));
    }

    private JPanel ongletCatalogue() {
        boolean admin = session.peut(Permission.GERER_CATALOGUE);
        JButton nouveau = Pages.principal("+ Nouvel acte");
        nouveau.addActionListener(e -> dialogueActe(null));
        modifierActe.addActionListener(e -> dialogueActe(acteSelectionne()));
        supprimerActe.addActionListener(e -> supprimerActe());
        modifierActe.setEnabled(false);
        supprimerActe.setEnabled(false);
        tableCatalogue.getSelectionModel().addListSelectionListener(e -> {
            boolean s = acteSelectionne() != null;
            modifierActe.setEnabled(s);
            supprimerActe.setEnabled(s);
        });
        Pages.alignerADroite(tableCatalogue, 1);
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(new ThemedLabel(admin ? "Tarifs en MAD (modifiables par l'administrateur)" : "Tarifs en vigueur (MAD)",
                ThemedLabel.Style.SOUS_TITRE), BorderLayout.WEST);
        if (admin) {
            haut.add(Pages.rangee(supprimerActe, modifierActe, nouveau), BorderLayout.EAST);
        }
        return onglet(haut, Pages.carte(tableCatalogue));
    }

    private static JPanel onglet(JPanel haut, JPanel contenu) {
        JPanel p = new FondPanel(new BorderLayout(0, 12));
        p.setBorder(new javax.swing.border.EmptyBorder(14, 0, 0, 0));
        haut.setOpaque(false);
        p.add(haut, BorderLayout.NORTH);
        p.add(contenu, BorderLayout.CENTER);
        return p;
    }

    static Color couleurStatut(String libelle) {
        if (StatutFacture.PAYEE.getLibelle().equals(libelle)) {
            return Theme.SUCCES;
        }
        return StatutFacture.PARTIELLE.getLibelle().equals(libelle) ? Theme.AVERTISSEMENT : Theme.ERREUR;
    }

    private static void remplir(DefaultTableModel m, List<Facture> liste) {
        m.setRowCount(0);
        for (Facture f : liste) {
            m.addRow(new Object[]{f.getNumero(), Formats.date(f.getDate()), f.getPatient().getNomComplet(),
                    Formats.montant(f.getTotal()), Formats.montant(f.getTotalPaye()), Formats.montant(f.getReste()),
                    f.getStatut().getLibelle()});
        }
    }

    private void chargerFactures() {
        UiTask.executer(service::factures, liste -> {
            factures = liste;
            remplir(modeleFactures, liste);
        }, t -> Pages.erreur(this, t));
    }

    private void chargerImpayes() {
        UiTask.executer(service::impayes, liste -> {
            impayes = liste;
            remplir(modeleImpayes, liste);
            BigDecimal total = liste.stream().map(Facture::getReste).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalImpayes.setText("Total des impayés : " + Formats.montant(total) + "  (" + liste.size() + " facture"
                    + (liste.size() > 1 ? "s" : "") + ")");
        }, t -> Pages.erreur(this, t));
    }

    private void chargerCatalogue() {
        UiTask.executer(service::catalogue, liste -> {
            catalogue = liste;
            modeleCatalogue.setRowCount(0);
            for (Acte a : liste) {
                modeleCatalogue.addRow(new Object[]{a.getLibelle(), Formats.montant(a.getPrix())});
            }
        }, t -> Pages.erreur(this, t));
    }

    private Facture factureSelectionnee(JTable table, List<Facture> liste) {
        int l = table.getSelectedRow();
        return l >= 0 && l < liste.size() ? liste.get(table.convertRowIndexToModel(l)) : null;
    }

    private Acte acteSelectionne() {
        int l = tableCatalogue.getSelectedRow();
        return l >= 0 && l < catalogue.size() ? catalogue.get(tableCatalogue.convertRowIndexToModel(l)) : null;
    }

    // ------------------------------------------------------------------ actions

    private void nouvelleFacture() {
        UiTask.executer(() -> new Object[]{service.patients(), service.catalogue()}, r -> {
            @SuppressWarnings("unchecked")
            List<Patient> patients = (List<Patient>) r[0];
            @SuppressWarnings("unchecked")
            List<Acte> actes = (List<Acte>) r[1];
            if (patients.isEmpty()) {
                Pages.erreur(this, new com.dentacare.exception.ValidationException("Aucun patient : créez d'abord un dossier."));
                return;
            }
            FactureDialog d = new FactureDialog(SwingUtilities.getWindowAncestor(this), service, patients, actes);
            d.setVisible(true);
            if (d.isEnregistre()) {
                tout();
                Toast.succes(this, "Facture créée");
            }
        }, t -> Pages.erreur(this, t));
    }

    private void ouvrirDetail(Facture f) {
        if (f == null) {
            return;
        }
        Window fenetre = SwingUtilities.getWindowAncestor(this);
        UiTask.executer(() -> service.facture(f.getId()), complete -> {
            FactureDetailDialog d = new FactureDetailDialog(fenetre, service, session, complete);
            d.setVisible(true);
            if (d.isModifie()) {
                tout();
                Toast.succes(this, "Paiement enregistré");
            }
        }, t -> Pages.erreur(this, t));
    }

    private void supprimerFacture() {
        Facture f = factureSelectionnee(tableFactures, factures);
        if (f == null || !Pages.confirmer(this, "Supprimer la facture " + f.getNumero() + " ? Les actes réalisés redeviendront « à facturer ».", "Supprimer la facture")) {
            return;
        }
        UiTask.executer(() -> {
            service.supprimerFacture(f.getId());
            return Boolean.TRUE;
        }, ok -> tout(), t -> Pages.erreur(this, t));
    }

    private void dialogueActe(Acte existant) {
        ActeDialog d = new ActeDialog(SwingUtilities.getWindowAncestor(this), service, existant);
        d.setVisible(true);
        if (d.isEnregistre()) {
            chargerCatalogue();
            Toast.succes(this, "Catalogue mis à jour");
        }
    }

    private void supprimerActe() {
        Acte a = acteSelectionne();
        if (a == null || !Pages.confirmer(this, "Supprimer l'acte « " + a.getLibelle() + " » du catalogue ?", "Supprimer l'acte")) {
            return;
        }
        UiTask.executer(() -> {
            service.supprimerActe(a.getId());
            return Boolean.TRUE;
        }, ok -> chargerCatalogue(), t -> Pages.erreur(this, t));
    }
}
