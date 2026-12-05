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
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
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

    public MainFrame(AppContext ctx) {
        super("DentaCare");
        this.ctx = ctx;
        enregistrerModules();

        setIconImage(Ui.iconeApplication());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(creerBarreLaterale(), BorderLayout.WEST);
        contenu.setBorder(new EmptyBorder(28, 32, 28, 32));
        add(contenu, BorderLayout.CENTER);

        afficher(AppModule.ACCUEIL);
        setSize(1280, 800);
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
        fabriques.put(AppModule.ACCUEIL, () -> new AccueilPanel(ctx));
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

    private void afficher(AppModule module) {
        if (!crees.contains(module)) {
            Supplier<JComponent> fabrique = fabriques.getOrDefault(module, () -> new ModulePlaceholderPanel(module));
            contenu.add(fabrique.get(), module.name());
            crees.add(module);
        }
        cartes.show(contenu, module.name());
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

        LogoPanel logo = new LogoPanel(34, true, false);
        logo.setBorder(new EmptyBorder(0, 6, 24, 0));
        barre.add(logo, BorderLayout.NORTH);

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        ButtonGroup groupe = new ButtonGroup();
        for (AppModule module : AppModule.values()) {
            if (!module.accessiblePour(ctx.session())) {
                continue;
            }
            NavButton b = new NavButton(module.getLibelle());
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
        themeSombre.addActionListener(e -> Theme.setSombre(themeSombre.isSelected()));
        pied.add(themeSombre);
        pied.add(Box.createVerticalStrut(12));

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

    /** Bouton de navigation : actif = fond turquoise + texte bleu profond, coins de 10 px. */
    private static final class NavButton extends JToggleButton {

        NavButton(String texte) {
            super(texte);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setHorizontalAlignment(LEFT);
            setBorder(new EmptyBorder(11, 16, 11, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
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
            setForeground(isSelected() ? Theme.BLEU_PROFOND : Theme.barreLateraleTexte());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected()) {
                g2.setColor(Theme.TURQUOISE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(255, 255, 255, 24));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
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
            setForeground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(255, 255, 255, 80), 1, true),
                    new EmptyBorder(8, 14, 8, 14)));
        }
    }
}
