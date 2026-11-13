package com.dentacare.ui;

import com.dentacare.model.Utilisateur;
import com.dentacare.service.AuthService;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/** Gestion des comptes (administrateur) : création, activation / désactivation, mot de passe (AUTH-4). */
final class UtilisateursPanel extends FondPanel {

    private static final String[] COLONNES = {"Identifiant", "Nom complet", "Rôle", "Statut"};

    private final AuthService auth;
    private final DefaultTableModel modele = new DefaultTableModel(COLONNES, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private final JButton boutonEtat = new JButton("Activer / Désactiver");
    private final JButton boutonMotDePasse = new JButton("Réinitialiser le mot de passe");
    private List<Utilisateur> donnees = new ArrayList<>();

    UtilisateursPanel(AuthService auth) {
        super(new BorderLayout(0, 20));
        this.auth = auth;

        add(creerEntete(), BorderLayout.NORTH);
        add(creerTable(), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> actualiserBoutons());
        actualiserBoutons();
        charger();
    }

    private JPanel creerEntete() {
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        ThemedLabel titre = new ThemedLabel("Utilisateurs", ThemedLabel.Style.TITRE);
        ThemedLabel sousTitre = new ThemedLabel("Comptes d'accès au cabinet", ThemedLabel.Style.SOUS_TITRE);
        titre.setAlignmentX(LEFT_ALIGNMENT);
        sousTitre.setAlignmentX(LEFT_ALIGNMENT);
        titres.add(titre);
        titres.add(Box.createVerticalStrut(4));
        titres.add(sousTitre);

        JButton nouveau = new JButton("+ Nouvel utilisateur");
        nouveau.setFont(nouveau.getFont().deriveFont(Font.BOLD));
        nouveau.putClientProperty("JButton.buttonType", "default");
        nouveau.addActionListener(e -> nouvelUtilisateur());
        boutonEtat.addActionListener(e -> basculerEtat());
        boutonMotDePasse.addActionListener(e -> reinitialiserMotDePasse());

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        actions.add(boutonEtat);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(boutonMotDePasse);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(nouveau);

        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titres, BorderLayout.WEST);
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.add(actions, BorderLayout.SOUTH);
        entete.add(droite, BorderLayout.EAST);
        return entete;
    }

    private JPanel creerTable() {
        table.setRowHeight(40);
        table.setShowVerticalLines(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(3).setCellRenderer(new StatutRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(160);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);

        JScrollPane defilement = new JScrollPane(table);
        defilement.setBorder(null);
        defilement.getViewport().setOpaque(false);

        CardPanel carte = new CardPanel(new BorderLayout(), 14);
        carte.setBorder(new EmptyBorder(8, 8, 8, 8));
        carte.add(defilement, BorderLayout.CENTER);
        return carte;
    }

    // ------------------------------------------------------------------ actions

    private void charger() {
        UiTask.executer(auth::listerUtilisateurs, liste -> {
            donnees = liste;
            modele.setRowCount(0);
            for (Utilisateur u : liste) {
                modele.addRow(new Object[]{u.getLogin(), u.getNomComplet(), u.getRole().getLibelle(),
                        u.isActif() ? "Actif" : "Désactivé"});
            }
            actualiserBoutons();
        }, this::afficherErreur);
    }

    private void nouvelUtilisateur() {
        UtilisateurDialog dialogue = new UtilisateurDialog(SwingUtilities.getWindowAncestor(this), auth);
        dialogue.setVisible(true);
        if (dialogue.isCree()) {
            charger();
        }
    }

    private void basculerEtat() {
        Utilisateur u = selection();
        if (u == null) {
            return;
        }
        boolean nouvelEtat = !u.isActif();
        if (!nouvelEtat) {
            int choix = JOptionPane.showConfirmDialog(this,
                    "Désactiver le compte « " + u.getLogin() + " » ? L'utilisateur ne pourra plus se connecter.",
                    "Désactiver le compte", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choix != JOptionPane.YES_OPTION) {
                return;
            }
        }
        UiTask.executer(() -> {
            auth.changerEtat(u.getId(), nouvelEtat);
            return Boolean.TRUE;
        }, ok -> charger(), this::afficherErreur);
    }

    private void reinitialiserMotDePasse() {
        Utilisateur u = selection();
        if (u == null) {
            return;
        }
        JPasswordField champ = new JPasswordField(20);
        Object[] contenu = {
                "Nouveau mot de passe pour « " + u.getLogin() + " » (" + AuthService.LONGUEUR_MIN_MOT_DE_PASSE
                        + " caractères minimum) :", champ};
        int choix = JOptionPane.showConfirmDialog(this, contenu, "Réinitialiser le mot de passe",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }
        String nouveau = new String(champ.getPassword());
        UiTask.executer(() -> {
            auth.reinitialiserMotDePasse(u.getId(), nouveau);
            return Boolean.TRUE;
        }, ok -> JOptionPane.showMessageDialog(this, "Mot de passe modifié.", "DentaCare",
                JOptionPane.INFORMATION_MESSAGE), this::afficherErreur);
    }

    private Utilisateur selection() {
        int ligne = table.getSelectedRow();
        return (ligne >= 0 && ligne < donnees.size()) ? donnees.get(table.convertRowIndexToModel(ligne)) : null;
    }

    private void actualiserBoutons() {
        Utilisateur u = selection();
        boutonEtat.setEnabled(u != null);
        boutonMotDePasse.setEnabled(u != null);
        boutonEtat.setText(u != null && !u.isActif() ? "Activer" : "Désactiver");
    }

    private void afficherErreur(Throwable erreur) {
        JOptionPane.showMessageDialog(this, UiTask.message(erreur), "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    // ------------------------------------------------------------------ rendu

    /** Statut en vert (Actif) ou rouge (Désactivé), en gras. */
    private static final class StatutRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object valeur, boolean selectionne,
                                                        boolean focus, int ligne, int colonne) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, valeur, selectionne, focus, ligne, colonne);
            l.setFont(l.getFont().deriveFont(Font.BOLD));
            l.setHorizontalAlignment(SwingConstants.LEFT);
            if (!selectionne) {
                l.setForeground("Actif".equals(valeur) ? Theme.SUCCES : Theme.ERREUR);
            }
            return l;
        }
    }
}
