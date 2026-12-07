package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.exception.AuthenticationException;
import com.dentacare.exception.DaoException;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

/** Écran de connexion (module Auth) — maquette 7.1 de la charte graphique. */
public final class LoginFrame extends JFrame {

    private final AppContext ctx;
    private final JTextField champLogin = new JTextField();
    private final JPasswordField champMotDePasse = new JPasswordField();
    private final AlertPanel alerte = new AlertPanel(290);
    private final JButton boutonConnexion = new JButton("Se connecter");

    public LoginFrame(AppContext ctx) {
        super("DentaCare — Connexion");
        this.ctx = ctx;
        setIconImage(Ui.iconeApplication());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(new FondDegrade());
        getContentPane().add(creerCarte());
        setSize(1000, 680);
        setMinimumSize(new Dimension(520, 600));
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(boutonConnexion);

        champLogin.addActionListener(e -> champMotDePasse.requestFocusInWindow());
        boutonConnexion.addActionListener(e -> seConnecter());
    }

    private JPanel creerCarte() {
        CardPanel carte = new CardPanel(new GridBagLayout(), 24) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(420, super.getPreferredSize().height);
            }
        };
        carte.setBorder(new EmptyBorder(32, 36, 32, 36));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        champLogin.putClientProperty("JTextField.placeholderText", "ex. secretaire.nadia");
        champLogin.setPreferredSize(new Dimension(100, 40));
        champMotDePasse.setPreferredSize(new Dimension(100, 40));
        champMotDePasse.putClientProperty("JPasswordField.showRevealButton", true);
        boutonConnexion.setFont(boutonConnexion.getFont().deriveFont(Font.BOLD));
        boutonConnexion.setPreferredSize(new Dimension(100, 42));

        int ligne = 0;
        ligne = ajouter(carte, g, ligne, new LogoPanel(44, false, true), 0);
        ligne = ajouter(carte, g, ligne, new ThemedLabel("Connexion", ThemedLabel.Style.SECTION), 26);
        ligne = ajouter(carte, g, ligne, new ThemedLabel("Accès réservé au personnel du cabinet", ThemedLabel.Style.SECONDAIRE), 2);
        ligne = ajouter(carte, g, ligne, new ThemedLabel("IDENTIFIANT", ThemedLabel.Style.LIBELLE_CHAMP), 20);
        ligne = ajouter(carte, g, ligne, champLogin, 6);
        ligne = ajouter(carte, g, ligne, new ThemedLabel("MOT DE PASSE", ThemedLabel.Style.LIBELLE_CHAMP), 14);
        ligne = ajouter(carte, g, ligne, champMotDePasse, 6);
        ligne = ajouter(carte, g, ligne, alerte, 14);
        ajouter(carte, g, ligne, boutonConnexion, 18);
        return carte;
    }

    private static int ajouter(JPanel parent, GridBagConstraints g, int ligne, java.awt.Component c, int haut) {
        g.gridy = ligne;
        g.insets = new Insets(haut, 0, 0, 0);
        parent.add(c, g);
        return ligne + 1;
    }

    // ------------------------------------------------------------------ connexion

    private void seConnecter() {
        String login = champLogin.getText();
        char[] saisie = champMotDePasse.getPassword();
        String motDePasse = new String(saisie);
        Arrays.fill(saisie, '\0');

        if (login.isBlank() || motDePasse.isEmpty()) {
            afficherErreur("Saisissez votre identifiant et votre mot de passe.");
            return;
        }

        alerte.masquer();
        boutonConnexion.setEnabled(false);
        boutonConnexion.setText("Connexion…");

        UiTask.executer(
                () -> {
                    com.dentacare.util.DatabaseInitializer.preparer();
                    return ctx.authService().login(login, motDePasse);
                },
                utilisateur -> {
                    dispose();
                    new MainFrame(ctx).setVisible(true);
                },
                erreur -> {
                    boutonConnexion.setEnabled(true);
                    boutonConnexion.setText("Se connecter");
                    champMotDePasse.setText("");
                    champMotDePasse.requestFocusInWindow();
                    if (erreur instanceof AuthenticationException) {
                        afficherErreur(erreur.getMessage());
                    } else if (erreur instanceof DaoException) {
                        afficherErreur("Base de données inaccessible. Vérifiez que MySQL est démarré "
                                + "et la configuration (db.local.properties : dataSource.pass).");
                    } else {
                        afficherErreur(UiTask.message(erreur));
                    }
                });
    }

    void afficherErreur(String message) {
        alerte.afficher(message);
    }

    // ------------------------------------------------------------------ fond

    /** Fond dégradé bleu profond vers turquoise sombre (comme la maquette). */
    private static final class FondDegrade extends JPanel {

        FondDegrade() {
            super(new GridBagLayout());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            java.awt.Color debut = Theme.isSombre() ? new java.awt.Color(0x0B1220) : Theme.BLEU_PROFOND;
            java.awt.Color fin = Theme.isSombre() ? new java.awt.Color(0x1E3A8A) : new java.awt.Color(0x2563EB);
            g2.setPaint(new GradientPaint(0, 0, debut, getWidth(), getHeight(), fin));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }
}
