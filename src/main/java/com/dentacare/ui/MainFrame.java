package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.Utilisateur;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JLabel;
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

    private final boolean admin;
    private AppModule courant = AppModule.ACCUEIL;
    private JLabel titreAdmin;
    /** Recherche globale du haut : masquée sur l'écran Patients, qui a déjà sa propre recherche. */
    private JTextField rechercheGlobale;
    private JComponent rechercheConteneur;

    public MainFrame(AppContext ctx) {
        this(ctx, AppModule.ACCUEIL);
    }

    /** Ouvre la fenêtre directement sur un module (utilisé après un changement de thème). */
    public MainFrame(AppContext ctx, AppModule depart) {
        super("DentaCare");
        this.ctx = ctx;
        this.admin = ctx.session().getUtilisateur().getRole() == com.dentacare.model.Role.ADMIN;
        if (admin) {
            Theme.entrerModeAdmin();
            contenu.updateUI(); // créé avant le changement de palette : on réapplique le fond
        }
        enregistrerModules();

        setIconImage(Ui.iconeApplication());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        if (admin) {
            add(creerShellAdmin(), BorderLayout.CENTER);
        } else {
            // Maquette « Bdentist » : cadre bleu vif, grand panneau gris arrondi, navigation en pilules en haut
            JPanel cadre = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    g.setColor(Theme.cadre());
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            };
            cadre.setOpaque(true);
            cadre.setBorder(new EmptyBorder(14, 14, 14, 14));
            JPanel panneau = new PanneauArrondi(new BorderLayout());
            panneau.add(creerNavigation(), BorderLayout.NORTH);
            contenu.setBorder(new EmptyBorder(14, 30, 30, 30));
            panneau.add(Fondu.envelopper(contenu, fondu), BorderLayout.CENTER);
            cadre.add(panneau, BorderLayout.CENTER);
            add(cadre, BorderLayout.CENTER);
        }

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
        fabriques.put(AppModule.ACCUEIL, () -> admin ? new AdminAccueilPanel(ctx, this::ouvrir) : ctx.session().getUtilisateur().getRole() == com.dentacare.model.Role.DENTISTE
                ? new DentisteAccueilPanel(ctx) : new AccueilPanel(ctx, this::ouvrir));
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
        if (titreAdmin != null) {
            titreAdmin.setText(module == AppModule.ACCUEIL ? "Accueil" : module.getLibelle());
        }
        if (rechercheConteneur != null) {
            rechercheConteneur.setVisible(module != AppModule.PATIENTS);
        }
    }

    // ------------------------------------------------------------------ navigation en pilules

    /** Grand panneau gris à coins arrondis posé sur le cadre bleu. */
    private static final class PanneauArrondi extends FondPanel {
        private final int rayon;

        PanneauArrondi(java.awt.LayoutManager layout) {
            this(layout, 60);
        }

        PanneauArrondi(java.awt.LayoutManager layout, int rayon) {
            super(layout);
            this.rayon = rayon;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.fond());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), rayon, rayon);
            g2.dispose();
        }
    }

    /** Pilule blanche (ou surface sombre) à coins complètement arrondis. */
    private static class Pilule extends JPanel {
        Pilule(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.surface());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Barre du haut : logo + onglets (pilules), recherche globale, réglages et carte de l'utilisateur. */
    private JPanel creerNavigation() {
        JPanel barre = new FondPanel(new BorderLayout(14, 0));
        barre.setOpaque(false);
        barre.setBorder(new EmptyBorder(16, 22, 8, 22));

        // logo + onglets
        Pilule onglets = new Pilule(new FlowLayout(FlowLayout.LEFT, 6, 0));
        onglets.setBorder(new EmptyBorder(8, 10, 8, 10));
        LogoPanel logo = new LogoPanel(30, false, false);
        logo.setBorder(new EmptyBorder(0, 0, 0, 14));
        onglets.add(logo);
        ButtonGroup groupe = new ButtonGroup();
        for (AppModule module : AppModule.values()) {
            if (!module.accessiblePour(ctx.session())) {
                continue;
            }
            NavButton b = new NavButton(module.getLibelle());
            b.addActionListener(e -> afficher(module));
            groupe.add(b);
            boutons.put(module, b);
            onglets.add(b);
        }
        JPanel gauche = new FondPanel(new BorderLayout());
        gauche.setOpaque(false);
        gauche.add(onglets, BorderLayout.CENTER);
        barre.add(gauche, BorderLayout.WEST);

        Pilule champ = creerRecherche(300, 56);
        barre.add(champ, BorderLayout.CENTER);

        // réglages + utilisateur
        JPanel droite = new FondPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        droite.setOpaque(false);
        droite.add(creerBoutonReglages());
        JPanel carte = creerCarteUtilisateur();
        droite.add(carte);
        barre.add(droite, BorderLayout.EAST);
        return barre;
    }

    private Pilule creerRecherche(int largeur, int hauteur) {
        JTextField recherche = new JTextField();
        rechercheGlobale = recherche;
        recherche.setOpaque(false);
        recherche.setBorder(new EmptyBorder(0, 6, 0, 18));
        recherche.putClientProperty("JTextField.placeholderText", "Rechercher un patient, un rendez-vous, un rapport…");
        recherche.putClientProperty("JTextField.leadingIcon", new Icones(Icones.Type.RECHERCHE, 18));
        recherche.putClientProperty("JTextField.showClearButton", true);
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
        Pilule champ = new Pilule(new BorderLayout());
        champ.setPreferredSize(new Dimension(largeur, hauteur));
        champ.setBorder(new EmptyBorder(0, 16, 0, 0));
        champ.add(recherche, BorderLayout.CENTER);
        champ.setVisible(courant != AppModule.PATIENTS);
        rechercheConteneur = champ;
        return champ;
    }

    private JPanel creerCarteUtilisateur() {
        CarteUtilisateur carte = new CarteUtilisateur(ctx.session().getUtilisateur());
        carte.setToolTipText("Mon profil, mes droits et mon mot de passe");
        carte.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        carte.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                ouvrirProfil();
            }
        });
        return carte;
    }

    // ------------------------------------------------------------------ coque administrateur

    /** Coque « Admin Dashboard » : dégradé indigo, grand panneau nuit, barre latérale arrondie, en-tête, contenu. */
    private JComponent creerShellAdmin() {
        JPanel cadre = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x6C7BFF), getWidth() * 0.6f, getHeight(), new Color(0x0A0E2A)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        cadre.setBorder(new EmptyBorder(20, 20, 20, 20));
        JPanel panneau = new PanneauArrondi(new BorderLayout(16, 0), 32);
        panneau.setBorder(new EmptyBorder(16, 16, 16, 16));
        panneau.add(creerBarreLateraleAdmin(), BorderLayout.WEST);

        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.add(creerEnteteAdmin(), BorderLayout.NORTH);
        contenu.setBorder(new EmptyBorder(6, 4, 4, 4));
        droite.add(Fondu.envelopper(contenu, fondu), BorderLayout.CENTER);
        panneau.add(droite, BorderLayout.CENTER);
        cadre.add(panneau, BorderLayout.CENTER);
        return cadre;
    }

    private void changerTheme(boolean sombre) {
        Fondu.theme(this, () -> {
            Theme.setSombre(sombre);
            // reconstruction complète : aucun composant ne garde les couleurs de l'ancien thème
            reconstruire();
        });
    }

    private JComponent creerEnteteAdmin() {
        JPanel entete = new JPanel(new BorderLayout(16, 0));
        entete.setOpaque(false);
        entete.setBorder(new EmptyBorder(6, 4, 12, 4));
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        ThemedLabel section = new ThemedLabel("Administration", ThemedLabel.Style.NOTE);
        titreAdmin = new JLabel("Accueil");
        titreAdmin.setFont(Theme.semiGras(titreAdmin.getFont(), 22f));
        titreAdmin.setForeground(Theme.texte());
        section.setAlignmentX(LEFT_ALIGNMENT);
        titreAdmin.setAlignmentX(LEFT_ALIGNMENT);
        titres.add(section);
        titres.add(titreAdmin);
        entete.add(titres, BorderLayout.WEST);
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 0));
        droite.setOpaque(false);
        droite.add(creerRecherche(300, 44));
        javax.swing.JButton theme = new javax.swing.JButton(Theme.isSombre() ? "Mode clair" : "Mode sombre");
        theme.addActionListener(e -> changerTheme(!Theme.isSombre()));
        droite.add(theme);
        droite.add(creerCarteUtilisateur());
        entete.add(droite, BorderLayout.EAST);
        return entete;
    }

    private JComponent creerBarreLateraleAdmin() {
        JPanel barre = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.surface());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 28, 28);
                g2.dispose();
            }
        };
        barre.setOpaque(false);
        barre.setPreferredSize(new Dimension(250, 0));
        barre.setBorder(new EmptyBorder(22, 14, 16, 14));

        LogoPanel logo = new LogoPanel(32, true, false);
        logo.setBorder(new EmptyBorder(0, 8, 22, 0));
        barre.add(logo, BorderLayout.NORTH);

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        ButtonGroup groupe = new ButtonGroup();
        for (AppModule module : AppModule.values()) {
            if (!module.accessiblePour(ctx.session())) {
                continue;
            }
            NavButton b = new NavButton(module == AppModule.ACCUEIL ? "Accueil" : module.getLibelle(), iconeDe(module));
            b.addActionListener(e -> afficher(module));
            groupe.add(b);
            boutons.put(module, b);
            nav.add(b);
            nav.add(Box.createVerticalStrut(4));
        }
        nav.add(Box.createVerticalStrut(20));
        ThemedLabel compte = new ThemedLabel("COMPTE", ThemedLabel.Style.NOTE);
        compte.setBorder(new EmptyBorder(0, 14, 8, 0));
        compte.setAlignmentX(LEFT_ALIGNMENT);
        nav.add(compte);
        NavButton profil = new NavButton("Mon profil", Icones.Type.PROFIL);
        profil.addActionListener(e -> {
            profil.setSelected(false);
            ouvrirProfil();
        });
        NavButton sortie = new NavButton("Se déconnecter", Icones.Type.DECONNEXION);
        sortie.addActionListener(e -> deconnecter());
        nav.add(profil);
        nav.add(Box.createVerticalStrut(4));
        nav.add(sortie);
        barre.add(nav, BorderLayout.CENTER);

        JPanel carte = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x222B66), getWidth(), getHeight(), new Color(0x161C4D)));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                g2.dispose();
            }
        };
        carte.setOpaque(false);
        carte.setLayout(new BoxLayout(carte, BoxLayout.Y_AXIS));
        carte.setBorder(new EmptyBorder(16, 16, 16, 16));
        JLabel t = new JLabel("Accès complet");
        t.setFont(Theme.semiGras(t.getFont(), 15f));
        t.setForeground(Theme.texte());
        ThemedLabel d = new ThemedLabel("<html>Comptes, patients, agenda, finances et statistiques.</html>", ThemedLabel.Style.NOTE);
        t.setAlignmentX(LEFT_ALIGNMENT);
        d.setAlignmentX(LEFT_ALIGNMENT);
        carte.add(t);
        carte.add(Box.createVerticalStrut(4));
        carte.add(d);
        barre.add(carte, BorderLayout.SOUTH);
        return barre;
    }

    private static Icones.Type iconeType(AppModule m) {
        return switch (m) {
            case ACCUEIL -> Icones.Type.TABLEAU;
            case PATIENTS -> Icones.Type.PATIENTS;
            case AGENDA -> Icones.Type.AGENDA;
            case FINANCE -> Icones.Type.FINANCE;
            case STATISTIQUES -> Icones.Type.STATS;
            default -> Icones.Type.UTILISATEURS;
        };
    }

    private static Icones.Type iconeDe(AppModule m) {
        return iconeType(m);
    }

    /** Bouton rond « réglages » : thème sombre, profil et déconnexion. */
    private JComponent creerBoutonReglages() {
        JButton b = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Theme.accentDoux() : Theme.surface());
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.setColor(Theme.bordure());
                g2.drawOval(0, 0, getWidth() - 1, getHeight() - 1);
                setForeground(Theme.texte());
                new Icones(Icones.Type.ROUAGE, 22).paintIcon(this, g2, (getWidth() - 22) / 2, (getHeight() - 22) / 2);
                g2.dispose();
            }
        };
        b.setPreferredSize(new Dimension(56, 56));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setToolTipText("Réglages");

        javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
        javax.swing.JCheckBoxMenuItem sombre = new javax.swing.JCheckBoxMenuItem("Thème sombre", Theme.isSombre());
        sombre.addActionListener(e -> {
            changerTheme(sombre.isSelected());
        });
        menu.add(sombre);
        javax.swing.JMenuItem profil = new javax.swing.JMenuItem("Mon profil");
        profil.addActionListener(e -> ouvrirProfil());
        menu.add(profil);
        menu.addSeparator();
        javax.swing.JMenuItem deconnexion = new javax.swing.JMenuItem("Se déconnecter");
        deconnexion.addActionListener(e -> {
            deconnecter();
        });
        menu.add(deconnexion);
        b.addActionListener(e -> menu.show(b, b.getWidth() - menu.getPreferredSize().width, b.getHeight() + 6));
        return b;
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
                    g2.setColor(Theme.surAccent());
                    g2.setFont(Theme.semiGras(getFont(), 14f));
                    java.awt.FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(initiales, (getWidth() - fm.stringWidth(initiales)) / 2,
                            (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                    g2.dispose();
                }
            };
            avatar.setOpaque(false);
            avatar.setPreferredSize(new Dimension(44, 44));
            add(avatar, BorderLayout.WEST);
            add(textes, BorderLayout.CENTER);
        }
    }

    /** 30 minutes sans activité : la session est fermée et l'écran de connexion réapparaît. */
    private void sessionExpiree() {
        ctx.authService().logout();
        dispose();
        Theme.quitterModeAdmin();
        new LoginFrame(ctx, "Session expirée après " + SurveillanceInactivite.MINUTES
                + " minutes d'inactivité. Reconnectez-vous.").setVisible(true);
    }

    private void deconnecter() {
        ctx.authService().logout();
        dispose();
        Theme.quitterModeAdmin();
        new LoginFrame(ctx).setVisible(true);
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

    // ------------------------------------------------------------------ composants

    /** Onglet de navigation : texte seul ; actif = pilule sombre (accent en thème sombre) et texte blanc. */
    private static final class NavButton extends JToggleButton {
        private final Icones icone;

        /** Onglet latéral (coque administrateur) : tuile d'icône + libellé. */
        NavButton(String texte, Icones.Type type) {
            super(texte);
            this.icone = new Icones(type, 18);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setHorizontalAlignment(LEFT);
            setBorder(new EmptyBorder(8, 58, 8, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
            addItemListener(e -> actualiserCouleur());
            actualiserCouleur();
        }

        NavButton(String texte) {
            super(texte);
            this.icone = null;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(11, 20, 11, 20));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
            if (icone != null) {
                setForeground(isSelected() ? Theme.texte() : Theme.texteSecondaire());
            } else {
                setForeground(isSelected() ? Color.WHITE : Theme.texte());
            }
            setFont(getFont().deriveFont(Font.PLAIN, 14f));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (icone != null) {
                int h = getHeight();
                if (isSelected()) {
                    g2.setColor(Theme.accentDoux());
                    g2.fillRoundRect(0, 0, getWidth(), h, 18, 18);
                } else if (getModel().isRollover()) {
                    g2.setColor(Widgets.alpha(Theme.accentDoux(), 110));
                    g2.fillRoundRect(0, 0, getWidth(), h, 18, 18);
                }
                int t = 34;
                int ty = (h - t) / 2;
                g2.setColor(isSelected() ? Theme.accent() : Theme.fond());
                g2.fillRoundRect(10, ty, t, t, 12, 12);
                Color ancien = getForeground();
                setForeground(isSelected() ? Color.WHITE : Theme.accent());
                icone.paintIcon(this, g2, 10 + (t - 18) / 2, ty + (t - 18) / 2);
                setForeground(ancien);
                g2.dispose();
                super.paintComponent(g);
                return;
            }
            if (isSelected()) {
                g2.setColor(Theme.isSombre() ? Theme.accent() : new Color(0x2B2B2B));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            } else if (getModel().isRollover()) {
                g2.setColor(Theme.fond());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
