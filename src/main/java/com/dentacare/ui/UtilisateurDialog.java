package com.dentacare.ui;

import com.dentacare.model.Role;
import com.dentacare.service.AuthService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/** Fenêtre de création d'un compte utilisateur. Les erreurs de validation s'affichent dans la fenêtre. */
final class UtilisateurDialog extends JDialog {

    private final AuthService auth;
    private final JTextField champLogin = new JTextField();
    private final JTextField champNom = new JTextField();
    private final JComboBox<Role> champRole = new JComboBox<>(Role.values());
    private final JPasswordField champMotDePasse = new JPasswordField();
    private final JPasswordField champConfirmation = new JPasswordField();
    private final AlertPanel alerte = new AlertPanel(340);
    private final JButton boutonCreer = new JButton("Créer le compte");
    private boolean cree;

    UtilisateurDialog(Window parent, AuthService auth) {
        super(parent, "Nouvel utilisateur", ModalityType.APPLICATION_MODAL);
        this.auth = auth;

        JPanel formulaire = new FondPanel(new GridBagLayout());
        formulaire.setBorder(new EmptyBorder(24, 28, 12, 28));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        int ligne = 0;
        ligne = champ(formulaire, g, ligne, "IDENTIFIANT", champLogin, 0);
        ligne = champ(formulaire, g, ligne, "NOM COMPLET", champNom, 14);
        ligne = champ(formulaire, g, ligne, "RÔLE", champRole, 14);
        ligne = champ(formulaire, g, ligne, "MOT DE PASSE (8 CARACTÈRES MINIMUM)", champMotDePasse, 14);
        ligne = champ(formulaire, g, ligne, "CONFIRMATION DU MOT DE PASSE", champConfirmation, 14);
        g.gridy = ligne;
        g.insets = new Insets(14, 0, 0, 0);
        formulaire.add(alerte, g);

        JButton annuler = new JButton("Annuler");
        annuler.addActionListener(e -> dispose());
        boutonCreer.setFont(boutonCreer.getFont().deriveFont(Font.BOLD));
        boutonCreer.putClientProperty("JButton.buttonType", "default");
        boutonCreer.addActionListener(e -> creer());
        JPanel boutons = new FondPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setBorder(new EmptyBorder(8, 28, 20, 28));
        boutons.add(annuler);
        boutons.add(boutonCreer);

        setLayout(new BorderLayout());
        add(formulaire, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(boutonCreer);
        setMinimumSize(new Dimension(440, 0));
        pack();
        setLocationRelativeTo(parent);
    }

    private static int champ(JPanel parent, GridBagConstraints g, int ligne, String libelle,
                             java.awt.Component composant, int haut) {
        g.gridy = ligne;
        g.insets = new Insets(haut, 0, 0, 0);
        parent.add(new ThemedLabel(libelle, ThemedLabel.Style.LIBELLE_CHAMP), g);
        g.gridy = ligne + 1;
        g.insets = new Insets(6, 0, 0, 0);
        composant.setPreferredSize(new Dimension(100, 38));
        parent.add(composant, g);
        return ligne + 2;
    }

    private void creer() {
        String mdp = new String(champMotDePasse.getPassword());
        if (!mdp.equals(new String(champConfirmation.getPassword()))) {
            alerte.afficher("Les deux mots de passe ne sont pas identiques.");
            pack();
            return;
        }
        alerte.masquer();
        boutonCreer.setEnabled(false);
        String login = champLogin.getText();
        String nom = champNom.getText();
        Role role = (Role) champRole.getSelectedItem();
        UiTask.executer(() -> auth.creerUtilisateur(login, nom, mdp, role),
                u -> {
                    cree = true;
                    dispose();
                },
                erreur -> {
                    boutonCreer.setEnabled(true);
                    alerte.afficher(UiTask.message(erreur));
                    pack();
                });
    }

    boolean isCree() {
        return cree;
    }
}
