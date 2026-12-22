package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.Utilisateur;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** Fenêtre principale : barre latérale de navigation (selon les droits du rôle) + zone de contenu. */
public final class MainFrame extends JFrame {

    private final AppContext ctx;
    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = new FondPanel(cartes);
    private final Map<AppModule, Supplier<JComponent>> fabriques = new EnumMap<>(AppModule.class);
    private final Map<AppModule, NavButton> boutons = new EnumMap<>(AppModule.class);
    private final Set<AppModule> crees = EnumSet.noneOf(AppModule.class);
    private final Map<AppModule, JComponent> instances = new EnumMap<>(AppModule.class);

    private final Fondu fondu = new Fondu();
    private final SurveillanceInactivite inactivite;

    private AppModule courant = AppModule.ACCUEIL;

    public MainFrame(AppContext ctx) {
        this(ctx, AppModule.ACCUEIL);
    }

    /** Ouvre la fenêtre directement sur un module (utilisé après un changement de thème). */
    public MainFrame(AppContext ctx, AppModule depart) {
        super("DentaCare");
        this.ctx = ctx;
        enregistrerModules();

        setIconImage(Ui.iconeApplication());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(creerBarreLaterale(), BorderLayout.WEST);
        contenu.setBorder(new EmptyBorder(8, 32, 28, 32));
        JPanel droite = new FondPanel(new BorderLayout());
        droite.add(creerBarreHaute(), BorderLayout.NORTH);
        droite.add(Fondu.envelopper(contenu, fondu), BorderLayout.CENTER);
        add(droite, BorderLayout.CENTER);

        afficher(depart);
        inactivite = new SurveillanceInactivite(this::sessionExpiree);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                inactivite.arreter();
            }
        });
        setSize(1280, 800);
        setExtendedState(MAXIMIZED_BOTH);
        setMinimumSize(new Dimension(960, 600));
        setLocationRelativeTo(null);
    }

    /**
     * Association module -> écran. Quand un module est développé, il remplace SA ligne ci-dessous
     * (un module sans ligne affiche un écran provisoire). Une ligne par module, séparées par des
     * commentaires, pour éviter les conflits de fusion git.
     */
    private void enregistrerModules() {
        // ---- Sprint 1 : Auth
        fabriques.put(AppModule.ACCUEIL, () -> new AccueilPanel(ctx, this::ouvrir));
        fabriques.put(AppModule.UTILISATEURS, () -> new UtilisateursPanel(ctx.authService()));

        // ---- Sprint 2 : Patient
        fabriques.put(AppModule.PATIENTS, () -> new PatientPanel(ctx.patientService(), ctx.session()));

        // ---- Sprint 3 : Agenda / RDV
        fabriques.put(AppModule.AGENDA, () -> new AgendaPanel(ctx.agendaService(), ctx.session()));

        // ---- Sprint 4 : Finance
        fabriques.put(AppModule.FINANCE, () -> new FinancePanel(ctx.financeService(), ctx.session()));

        // ---- Sprint 5 : Statistiques
        fabriques.put(AppModule.STATISTIQUES, () -> new StatistiquesPanel(ctx.statistiqueService()));
    }

    /** Navigation depuis l'accueil : affiche le module et, si demandé, ouvre sa fenêtre de création. */
    private void ouvrir(AppModule module, boolean dialogue) {
        afficher(module);
        if (dialogue) {
            if (instances.get(module) instanceof PatientPanel pp) {
                pp.nouveauPatient();
            } else if (instances.get(module) instanceof AgendaPanel ap) {
                ap.nouveauRdv();
            }
        }
    }

    private void afficher(AppModule module) {
        AppModule precedent = courant;
        courant = module;
        if (module == AppModule.ACCUEIL && module != precedent && crees.contains(module)) {
            // l'accueil est recalculé à chaque retour : les chiffres reflètent les créations et paiements récents
            contenu.remove(instances.get(module));
            crees.remove(module);
        }
        if (!crees.contains(module)) {
            Supplier<JComponent> fabrique = fabriques.getOrDefault(module, () -> new ModulePlaceholderPanel(module));
            JComponent ecran = fabrique.get();
            instances.put(module, ecran);
            contenu.add(ecran, module.name());
            crees.add(module);
        }
        boolean changement = module != precedent;
        cartes.show(contenu, module.name());
        if (changement && isShowing()) {
            fondu.lancer(contenu);
        }
        NavButton bouton = boutons.get(module);
        if (bouton != null) {
            bouton.setSelected(true);
        }
    }

    // ------------------------------------------------------------------ barre latérale

    private JPanel creerBarreLaterale() {
        JPanel barre = new BarreLaterale();
        barre.setLayout(new BorderLayout());
        barre.setPreferredSize(new Dimension(250, 0));
        barre.setBorder(new EmptyBorder(24, 16, 20, 16));

        LogoPanel logo = new LogoPanel(34, false, false);
        logo.setBorder(new EmptyBorder(0, 6, 24, 0));
        barre.add(logo, BorderLayout.NORTH);

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        ButtonGroup groupe = new ButtonGroup();
        navigation.add(section("MENU"));
        boolean sectionAdmin = false;
        for (AppModule module : AppModule.values()) {
            if (!module.accessiblePour(ctx.session())) {
                continue;
            }
            if (module == AppModule.UTILISATEURS && !sectionAdmin) {
                sectionAdmin = true;
                navigation.add(Box.createVerticalStrut(14));
                navigation.add(section("ADMINISTRATION"));
            }
            NavButton b = new NavButton(module.getLibelle(), iconeDe(module));
            b.addActionListener(e -> afficher(module));
            groupe.add(b);
            boutons.put(module, b);
            navigation.add(b);
            navigation.add(Box.createVerticalStrut(4));
        }
        barre.add(navigation, BorderLayout.CENTER);
        barre.add(creerPiedBarre(), BorderLayout.SOUTH);
        return barre;
    }

    private static ThemedLabel section(String texte) {
        ThemedLabel l = new ThemedLabel(texte, ThemedLabel.Style.LIBELLE_CHAMP);
        l.setBorder(new EmptyBorder(6, 14, 8, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static Icones iconeDe(AppModule m) {
        Icones.Type t = switch (m) {
            case ACCUEIL -> Icones.Type.ACCUEIL;
            case PATIENTS -> Icones.Type.PATIENTS;
            case AGENDA -> Icones.Type.AGENDA;
            case FINANCE -> Icones.Type.FINANCE;
            case STATISTIQUES -> Icones.Type.STATS;
            default -> Icones.Type.UTILISATEURS;
        };
        return new Icones(t, 20);
    }

    /** Barre du haut : recherche globale de patients + carte de l'utilisateur connecté. */
    private JPanel creerBarreHaute() {
        JPanel barre = new FondPanel(new BorderLayout(16, 0));
        barre.setBorder(new EmptyBorder(18, 32, 10, 32));

        JTextField recherche = new JTextField();
        recherche.putClientProperty("JTextField.placeholderText", "Rechercher un patient (nom, téléphone, n° de dossier)…");
        recherche.putClientProperty("JTextField.leadingIcon", new Icones(Icones.Type.RECHERCHE, 18));
        recherche.putClientProperty("JTextField.showClearButton", true);
        recherche.putClientProperty("JComponent.roundRect", true);
        recherche.setPreferredSize(new Dimension(460, 42));
        recherche.addActionListener(e -> {
            String texte = recherche.getText();
            if (ctx.session().peut(com.dentacare.security.Permission.CREER_MODIFIER_PATIENT)) {
                afficher(AppModule.PATIENTS);
                if (instances.get(AppModule.PATIENTS) instanceof PatientPanel pp) {
                    pp.rechercher(texte);
                }
            } else {
                Toast.indice(this, "La recherche de patients n'est pas disponible pour votre rôle");
            }
        });
        JPanel gauche = new FondPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        gauche.add(recherche);
        barre.add(gauche, BorderLayout.WEST);

        Utilisateur u = ctx.session().getUtilisateur();
        CarteUtilisateur carte = new CarteUtilisateur(u);
        carte.setToolTipText("Mon profil, mes droits et mon mot de passe");
        carte.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        carte.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                ouvrirProfil();
            }
        });
        barre.add(carte, BorderLayout.EAST);
        return barre;
    }

    /** Pastille d'initiales + nom + rôle (haut à droite). */
    private static final class CarteUtilisateur extends JPanel {
        private final String initiales;

        CarteUtilisateur(Utilisateur u) {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            String[] mots = u.getNomComplet().trim().split("\\s+");
            initiales = (mots[0].substring(0, 1) + (mots.length > 1 ? mots[mots.length - 1].substring(0, 1) : "")).toUpperCase();
            JPanel textes = new JPanel();
            textes.setOpaque(false);
            textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
            textes.add(new ThemedLabel(u.getNomComplet(), ThemedLabel.Style.BARRE_NOM));
            textes.add(new ThemedLabel(u.getRole().getLibelle(), ThemedLabel.Style.NOTE));
            JPanel avatar = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Theme.accent());
                    g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                    g2.setColor(Color.WHITE);
                    g2.setFont(getFont().deriveFont(Font.BOLD, 14f));
                    java.awt.FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(initiales, (getWidth() - fm.stringWidth(initiales)) / 2,
                            (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                    g2.dispose();
                }
            };
            avatar.setOpaque(false);
            avatar.setPreferredSize(new Dimension(42, 42));
            add(avatar, BorderLayout.WEST);
            add(textes, BorderLayout.CENTER);
        }
    }

    /** 30 minutes sans activité : la session est fermée et l'écran de connexion réapparaît. */
    private void sessionExpiree() {
        ctx.authService().logout();
        dispose();
        new LoginFrame(ctx, "Session expirée après " + SurveillanceInactivite.MINUTES
                + " minutes d'inactivité. Reconnectez-vous.").setVisible(true);
    }

    private void ouvrirProfil() {
        new ProfilDialog(this, ctx.authService(), ctx.session()).setVisible(true);
    }

    private void reconstruire() {
        java.awt.Rectangle zone = getBounds();
        int etat = getExtendedState();
        AppModule module = courant;
        dispose();
        MainFrame neuve = new MainFrame(ctx, module);
        if ((etat & MAXIMIZED_BOTH) == 0) {
            neuve.setBounds(zone);
        }
        neuve.setExtendedState(etat);
        neuve.setVisible(true);
    }

    private JPanel creerPiedBarre() {
        Utilisateur u = ctx.session().getUtilisateur();
        JPanel pied = new JPanel();
        pied.setOpaque(false);
        pied.setLayout(new BoxLayout(pied, BoxLayout.Y_AXIS));
        pied.setBorder(new EmptyBorder(0, 6, 0, 0));

        ThemedLabel nom = new ThemedLabel(u.getNomComplet(), ThemedLabel.Style.BARRE_NOM);
        ThemedLabel role = new ThemedLabel(u.getRole().getLibelle(), ThemedLabel.Style.BARRE_SECONDAIRE);
        nom.setAlignmentX(LEFT_ALIGNMENT);
        role.setAlignmentX(LEFT_ALIGNMENT);
        pied.add(nom);
        pied.add(role);
        pied.add(Box.createVerticalStrut(12));

        JCheckBox themeSombre = new BarreCheckBox("Thème sombre");
        themeSombre.setSelected(Theme.isSombre());
        themeSombre.setAlignmentX(LEFT_ALIGNMENT);
        themeSombre.addActionListener(e -> {
            Theme.setSombre(themeSombre.isSelected());
            // reconstruction complète : garantit qu'aucun composant ne garde les couleurs de l'ancien thème
            SwingUtilities.invokeLater(this::reconstruire);
        });
        pied.add(themeSombre);
        pied.add(Box.createVerticalStrut(12));

        JButton profil = new BarreBouton("Mon profil");
        profil.setAlignmentX(LEFT_ALIGNMENT);
        profil.addActionListener(e -> ouvrirProfil());
        pied.add(profil);
        pied.add(Box.createVerticalStrut(8));

        JButton deconnexion = new BarreBouton("Se déconnecter");
        deconnexion.setAlignmentX(LEFT_ALIGNMENT);
        deconnexion.addActionListener(e -> {
            ctx.authService().logout();
            dispose();
            new LoginFrame(ctx).setVisible(true);
        });
        pied.add(deconnexion);
        return pied;
    }

    // ------------------------------------------------------------------ composants de la barre

    /** Fond de la barre latérale (bleu profond en clair, #07121A en sombre). */
    private static final class BarreLaterale extends JPanel {
        @Override
        public void updateUI() {
            super.updateUI();
            setBackground(Theme.barreLaterale());
        }
    }

    /** Bouton de navigation : icône + texte ; actif = fond bleu doux, texte bleu, coins arrondis. */
    private static final class NavButton extends JToggleButton {

        NavButton(String texte, Icones icone) {
            super(texte, icone);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setHorizontalAlignment(LEFT);
            setIconTextGap(12);
            setBorder(new EmptyBorder(11, 14, 11, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            addItemListener(e -> actualiserCouleur());
            actualiserCouleur();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            setContentAreaFilled(false);
            setBorderPainted(false);
            actualiserCouleur();
        }

        private void actualiserCouleur() {
            setForeground(isSelected() ? Theme.accent() : Theme.barreLateraleTexte());
            setFont(getFont().deriveFont(isSelected() ? Font.BOLD : Font.PLAIN));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected()) {
                g2.setColor(Theme.accentDoux());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.setColor(Theme.accent());
                g2.fillRoundRect(0, 10, 4, getHeight() - 20, 4, 4);
            } else if (getModel().isRollover()) {
                g2.setColor(Theme.fond());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class BarreCheckBox extends JCheckBox {
        BarreCheckBox(String texte) {
            super(texte);
            setOpaque(false);
        }

        @Override
        public void updateUI() {
            super.updateUI();
            setOpaque(false);
            setForeground(Theme.barreLateraleTexte());
        }
    }

    private static final class BarreBouton extends JButton {
        BarreBouton(String texte) {
            super(texte);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            appliquer();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            appliquer();
        }

        private void appliquer() {
            setContentAreaFilled(false);
            setForeground(Theme.texte());
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.bordure(), 1, true),
                    new EmptyBorder(8, 14, 8, 14)));
        }
    }
}
