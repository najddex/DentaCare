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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

/** Écran de connexion (module Auth) : carte centrée sur fond clair, champs à icônes, deux actions. */
public final class LoginFrame extends JFrame {

    private final AppContext ctx;
    private final JTextField champLogin = new JTextField();
    private final JPasswordField champMotDePasse = new JPasswordField();
    private final AlertPanel alerte = new AlertPanel(290);
    private final JButton boutonConnexion = Pages.principal("Se connecter");

    private static final String PREF_LOGIN = "login.memorise";

    private final ThemedLabel erreurLogin = new ThemedLabel("", ThemedLabel.Style.NOTE);
    private final ThemedLabel erreurMotDePasse = new ThemedLabel("", ThemedLabel.Style.NOTE);
    private final javax.swing.JCheckBox souvenir = new javax.swing.JCheckBox("Enregistrer mon login");
    private final JButton boutonAnnuler = BoutonPrincipal.doux("Annuler");
    private final JPanel fond = new FondPanel(new GridBagLayout());
    private CarteAnimee carte;
    private float apparition;

    public LoginFrame(AppContext ctx) {
        this(ctx, null);
    }

    /** @param message information affichée sous le formulaire (ex. session expirée), ou null */
    public LoginFrame(AppContext ctx, String message) {
        super("DentaCare — Connexion");
        this.ctx = ctx;
        setIconImage(Ui.iconeApplication());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(fond);
        getContentPane().add(creerCarte());
        setSize(1000, 680);
        setMinimumSize(new Dimension(520, 600));
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(boutonConnexion);

        champLogin.addActionListener(e -> champMotDePasse.requestFocusInWindow());
        boutonConnexion.addActionListener(e -> seConnecter());
        boutonAnnuler.addActionListener(e -> annuler());
        champLogin.getDocument().addDocumentListener(effaceur(erreurLogin));
        champMotDePasse.getDocument().addDocumentListener(effaceur(erreurMotDePasse));

        String memorise = preferences().get(PREF_LOGIN, "");
        if (!memorise.isEmpty()) {
            champLogin.setText(memorise);
            souvenir.setSelected(true);
            addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowOpened(java.awt.event.WindowEvent e) {
                    champMotDePasse.requestFocusInWindow();
                }
            });
        }
        if (message != null) {
            afficherErreur(message);
        }
        demarrerApparition();
    }

    private static java.util.prefs.Preferences preferences() {
        return java.util.prefs.Preferences.userNodeForPackage(LoginFrame.class);
    }

    private static javax.swing.event.DocumentListener effaceur(ThemedLabel cible) {
        return new javax.swing.event.DocumentListener() {
            private void effacer() {
                cible.setText(" ");
            }

            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                effacer();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                effacer();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                effacer();
            }
        };
    }

    /** Entrée en douceur : la carte glisse de 24 px vers le haut en s'éclaircissant (~450 ms). */
    private void demarrerApparition() {
        apparition = 0f;
        long debut = System.nanoTime();
        javax.swing.Timer t = new javax.swing.Timer(12, null);
        t.addActionListener(e -> {
            float x = Math.min(1f, (System.nanoTime() - debut) / 450_000_000f);
            apparition = 1f - (float) Math.pow(1 - x, 3);
            carte.setDecalage(Math.round((1 - apparition) * 24), apparition);
            if (x >= 1f) {
                t.stop();
            }
        });
        t.setInitialDelay(60);
        t.start();
    }

    private JPanel creerCarte() {
        carte = new CarteAnimee();
        carte.setBorder(new EmptyBorder(36, 40, 36, 40));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        champLogin.putClientProperty("JTextField.placeholderText", "Nom d'utilisateur");
        champLogin.putClientProperty("JTextField.leadingIcon", new Icones(Icones.Type.UTILISATEUR, 18));
        champLogin.setPreferredSize(new Dimension(100, 44));
        champLogin.getAccessibleContext().setAccessibleName("Nom d'utilisateur");

        champMotDePasse.putClientProperty("JTextField.placeholderText", "Mot de passe");
        champMotDePasse.putClientProperty("JTextField.leadingIcon", new Icones(Icones.Type.CADENAS, 18));
        champMotDePasse.putClientProperty("JPasswordField.showRevealButton", true);
        champMotDePasse.setPreferredSize(new Dimension(100, 44));
        champMotDePasse.getAccessibleContext().setAccessibleName("Mot de passe");

        int ligne = 0;
        ligne = ajouter(carte, g, ligne, new LogoPanel(34, false, false), 0);
        ligne = ajouter(carte, g, ligne, new ThemedLabel("Bienvenue", ThemedLabel.Style.TITRE), 24);
        ligne = ajouter(carte, g, ligne, new ThemedLabel("Connectez-vous à votre espace de gestion", ThemedLabel.Style.SOUS_TITRE), 4);
        ligne = ajouter(carte, g, ligne, champLogin, 26);
        erreurLogin.setForeground(Theme.erreur());
        erreurLogin.setText(" ");
        ligne = ajouter(carte, g, ligne, erreurLogin, 3);
        ligne = ajouter(carte, g, ligne, champMotDePasse, 6);
        erreurMotDePasse.setForeground(Theme.erreur());
        erreurMotDePasse.setText(" ");
        ligne = ajouter(carte, g, ligne, erreurMotDePasse, 3);

        souvenir.setOpaque(false);
        javax.swing.JButton oublie = new javax.swing.JButton("Mot de passe oublié ?");
        oublie.putClientProperty("JButton.buttonType", "borderless");
        oublie.setFont(Theme.semiGras(oublie.getFont(), 13f));
        oublie.setForeground(Theme.isSombre() ? Theme.accent() : Theme.MARINE);
        oublie.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        oublie.addActionListener(e -> {
            RecuperationDialog d = new RecuperationDialog(this, ctx.authService(), champLogin.getText());
            d.setVisible(true);
            if (d.isValide()) {
                alerte.masquer();
                champMotDePasse.setText("");
                champMotDePasse.requestFocusInWindow();
                Toast.succes(carte, "Mot de passe réinitialisé : connectez-vous");
            }
        });
        JPanel options = new JPanel(new java.awt.BorderLayout());
        options.setOpaque(false);
        options.add(souvenir, java.awt.BorderLayout.WEST);
        options.add(oublie, java.awt.BorderLayout.EAST);
        ligne = ajouter(carte, g, ligne, options, 6);
        ligne = ajouter(carte, g, ligne, alerte, 10);

        JPanel actions = new JPanel(new java.awt.GridLayout(1, 2, 12, 0));
        actions.setOpaque(false);
        boutonConnexion.setPreferredSize(new Dimension(100, 44));
        boutonAnnuler.setPreferredSize(new Dimension(100, 44));
        actions.add(boutonConnexion);
        actions.add(boutonAnnuler);
        ajouter(carte, g, ligne, actions, 20);
        return carte;
    }

    /** Efface la saisie et les messages, et remet le curseur sur l'identifiant. */
    private void annuler() {
        champLogin.setText("");
        champMotDePasse.setText("");
        erreurLogin.setText(" ");
        erreurMotDePasse.setText(" ");
        champLogin.putClientProperty("JComponent.outline", null);
        champMotDePasse.putClientProperty("JComponent.outline", null);
        alerte.masquer();
        champLogin.requestFocusInWindow();
    }

    /** Carte de connexion avec décalage vertical et transparence animables. */
    private static final class CarteAnimee extends CardPanel {
        private int decalage = 24;
        private float alpha;

        CarteAnimee() {
            super(new GridBagLayout(), 14);
        }

        void setDecalage(int d, float a) {
            decalage = d;
            alpha = a;
            if (getParent() != null) {
                getParent().repaint();
            }
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(460, super.getPreferredSize().height);
        }

        @Override
        public void paint(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(0, decalage);
            g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, alpha))));
            super.paint(g2);
            g2.dispose();
        }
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

        boolean incomplet = false;
        if (login.isBlank()) {
            erreurLogin.setText("Saisissez votre identifiant.");
            champLogin.putClientProperty("JComponent.outline", "error");
            incomplet = true;
        } else {
            champLogin.putClientProperty("JComponent.outline", null);
        }
        if (motDePasse.isEmpty()) {
            erreurMotDePasse.setText("Saisissez votre mot de passe.");
            champMotDePasse.putClientProperty("JComponent.outline", "error");
            incomplet = true;
        } else {
            champMotDePasse.putClientProperty("JComponent.outline", null);
        }
        if (incomplet) {
            alerte.masquer();
            (login.isBlank() ? champLogin : champMotDePasse).requestFocusInWindow();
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
                    if (souvenir.isSelected()) {
                        preferences().put(PREF_LOGIN, login.trim());
                    } else {
                        preferences().remove(PREF_LOGIN);
                    }
                    dispose();
                    if (utilisateur.getRole() == com.dentacare.model.Role.ADMIN) {
                        Theme.entrerModeAdmin();
                    }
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
}
