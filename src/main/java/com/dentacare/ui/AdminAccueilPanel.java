package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutRdv;
import com.dentacare.model.Utilisateur;
import com.dentacare.service.StatistiqueService.Rapport;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Écran d'accueil de l'administrateur, style « Admin Dashboard » : tuiles de chiffres, courbe des encaissements,
 * jauge de présence, tableau des comptes et raccourcis vers tous les modules (patients, agenda, finance, statistiques, comptes).
 */
final class AdminAccueilPanel extends FondPanel {

    private static final Color ROSE = new Color(0xFF5FA2);
    private static final Color ORANGE = new Color(0xFF8A4C);
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int GOUTTIERE = 16;

    private final AppContext ctx;
    private final BiConsumer<AppModule, Boolean> navigation;

    private final Tuile tEncaisse = new Tuile("Encaissé ce mois", Icones.Type.FINANCE, new Color(0xFF7BA8), new Color(0xFF4D7E));
    private final Tuile tPatients = new Tuile("Patients actifs", Icones.Type.PATIENTS, new Color(0xFFA25F), new Color(0xFF7A3D));
    private final Tuile tRdv = new Tuile("RDV cette semaine", Icones.Type.AGENDA, new Color(0x8D9BFF), new Color(0x6C7BFF));
    private final Tuile tComptes = new Tuile("Comptes actifs", Icones.Type.UTILISATEURS, new Color(0x6FD6C2), new Color(0x2FB59E));
    private final Courbe courbe = new Courbe();
    private final Cercle cercle = new Cercle();
    private final JLabel deltaRdv = petit("…");
    private final JLabel vImpayes = grand("…");
    private final JLabel noteImpayes = petit(" ");
    private final JPanel lignesComptes = new JPanel();

    AdminAccueilPanel(AppContext ctx, BiConsumer<AppModule, Boolean> navigation) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.navigation = navigation;

        AccueilPanel.Page page = new AccueilPanel.Page();
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridx = 0;
        g.weightx = 1;
        g.gridy = 0;
        g.insets = new Insets(0, 0, GOUTTIERE, 0);
        page.add(tuiles(), g);
        g.gridy = 1;
        g.weighty = 1;
        page.add(ligne(new double[]{2.3, 1}, carteCourbe(), carteApercu()), g);
        g.gridy = 2;
        g.insets = new Insets(0, 0, 0, 0);
        page.add(ligne(new double[]{2.3, 1}, carteComptes(), colonneDroite()), g);

        JScrollPane defilement = new JScrollPane(page);
        defilement.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        defilement.getVerticalScrollBar().setUnitIncrement(18);
        add(defilement, BorderLayout.CENTER);
        charger();
    }

    // ================================================================== briques

    private static JLabel petit(String t) {
        JLabel l = new JLabel(t);
        l.setFont(Widgets.police(12.5f));
        l.setForeground(Theme.texteSecondaire());
        return l;
    }

    private static JLabel grand(String t) {
        JLabel l = new JLabel(t);
        l.setFont(Widgets.gras(26f));
        l.setForeground(Theme.texte());
        return l;
    }

    private static JLabel titre(String t) {
        JLabel l = new JLabel(t);
        l.setFont(Widgets.gras(17f));
        l.setForeground(Theme.texte());
        return l;
    }

    private static JPanel ligne(double[] poids, JComponent... cartes) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        for (int i = 0; i < cartes.length; i++) {
            g.gridx = i;
            g.weightx = poids[i];
            g.insets = new Insets(0, i == 0 ? 0 : GOUTTIERE / 2, 0, i == cartes.length - 1 ? 0 : GOUTTIERE / 2);
            p.add(cartes[i], g);
        }
        return p;
    }

    private static CardPanel carte(JComponent contenu, int hautMin) {
        CardPanel c = new CardPanel(new BorderLayout(), 28) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(Math.max(200, d.width), Math.max(hautMin, d.height));
            }
        };
        c.setBorder(new EmptyBorder(20, 24, 18, 24));
        c.add(contenu, BorderLayout.CENTER);
        c.setMinimumSize(new Dimension(120, hautMin));
        return c;
    }

    // ================================================================== tuiles

    private JComponent tuiles() {
        JPanel p = new JPanel(new GridLayout(1, 4, GOUTTIERE, 0));
        p.setOpaque(false);
        p.add(tEncaisse);
        p.add(tPatients);
        p.add(tRdv);
        p.add(tComptes);
        return p;
    }

    /** Tuile : libellé, valeur, variation, et carré d'icône en dégradé. */
    private static final class Tuile extends CardPanel {
        private final JLabel valeur = grand("…");
        private final JLabel variation = new JLabel(" ");

        Tuile(String libelle, Icones.Type icone, Color c1, Color c2) {
            super(new BorderLayout(), 24);
            setBorder(new EmptyBorder(16, 22, 16, 20));
            JPanel textes = new JPanel();
            textes.setOpaque(false);
            textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
            JLabel l = petit(libelle);
            variation.setFont(Widgets.gras(12.5f));
            variation.setForeground(Theme.accent());
            l.setAlignmentX(LEFT_ALIGNMENT);
            valeur.setAlignmentX(LEFT_ALIGNMENT);
            variation.setAlignmentX(LEFT_ALIGNMENT);
            textes.add(l);
            textes.add(Box.createVerticalStrut(2));
            textes.add(valeur);
            textes.add(variation);
            add(textes, BorderLayout.CENTER);
            JPanel carre = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = Widgets.g2(g);
                    g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2));
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                    setForeground(Color.WHITE);
                    new Icones(icone, 22).paintIcon(this, g2, (getWidth() - 22) / 2, (getHeight() - 22) / 2);
                    g2.dispose();
                }
            };
            carre.setOpaque(false);
            carre.setPreferredSize(new Dimension(48, 48));
            JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            droite.setOpaque(false);
            droite.add(carre);
            add(droite, BorderLayout.EAST);
        }

        void set(String v, String variationTexte, Color couleur) {
            valeur.setText(v);
            variation.setText(variationTexte);
            variation.setForeground(couleur);
        }
    }

    // ================================================================== courbe des encaissements

    private JComponent carteCourbe() {
        JLabel legende = new JLabel("<html><span style='color:#6C7BFF'>●</span> Encaissements &nbsp;&nbsp; "
                + "<span style='color:#FF5FA2'>●</span> Nouveaux patients (échelle relative)</html>");
        legende.setFont(Widgets.police(12.5f));
        legende.setForeground(Theme.texteSecondaire());
        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        JLabel t = titre("Vue d'ensemble des revenus");
        t.setAlignmentX(LEFT_ALIGNMENT);
        legende.setAlignmentX(LEFT_ALIGNMENT);
        haut.add(t);
        haut.add(legende);
        JPanel contenu = new JPanel(new BorderLayout(0, 8));
        contenu.setOpaque(false);
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(courbe, BorderLayout.CENTER);
        return carte(contenu, 280);
    }

    /** Courbes lissées avec aire dégradée, quadrillage en pointillés et axe des mois. */
    private static final class Courbe extends JComponent {
        private String[] mois = new String[0];
        private double[] revenus = new double[0];
        private double[] patients = new double[0];

        Courbe() {
            setPreferredSize(new Dimension(400, 220));
        }

        void set(String[] mois, double[] revenus, double[] patients) {
            this.mois = mois;
            this.revenus = revenus;
            this.patients = patients;
            repaint();
        }

        private static double pasNet(double x) {
            if (x <= 0) {
                return 1;
            }
            double mag = Math.pow(10, Math.floor(Math.log10(x)));
            double n = x / mag;
            return (n <= 1 ? 1 : n <= 2 ? 2 : n <= 2.5 ? 2.5 : n <= 5 ? 5 : 10) * mag;
        }

        private static Path2D lissee(double[] v, double x0, double dx, double base, double haut, double max, boolean ferme) {
            int n = v.length;
            double[] xs = new double[n];
            double[] ys = new double[n];
            for (int i = 0; i < n; i++) {
                xs[i] = x0 + dx * i;
                ys[i] = base - (v[i] / max) * (base - haut);
            }
            Path2D p = new Path2D.Double();
            if (n == 0) {
                return p;
            }
            p.moveTo(xs[0], ys[0]);
            for (int i = 0; i < n - 1; i++) {
                double xa = i > 0 ? xs[i - 1] : xs[i];
                double ya = i > 0 ? ys[i - 1] : ys[i];
                double xd = i + 2 < n ? xs[i + 2] : xs[i + 1];
                double yd = i + 2 < n ? ys[i + 2] : ys[i + 1];
                double c1y = Math.min(base, Math.max(haut, ys[i] + (ys[i + 1] - ya) / 6));
                double c2y = Math.min(base, Math.max(haut, ys[i + 1] - (yd - ys[i]) / 6));
                p.curveTo(xs[i] + (xs[i + 1] - xa) / 6, c1y, xs[i + 1] - (xd - xs[i]) / 6, c2y, xs[i + 1], ys[i + 1]);
            }
            if (ferme) {
                p.lineTo(xs[n - 1], base);
                p.lineTo(xs[0], base);
                p.closePath();
            }
            return p;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Widgets.g2(g);
            int w = getWidth();
            int h = getHeight();
            int gauche = 46;
            int base = h - 26;
            int haut = 10;
            double max = 0;
            for (double v : revenus) {
                max = Math.max(max, v);
            }
            double pas = pasNet(max / 4);
            double sommet = pas * 4;
            g2.setFont(Widgets.police(11.5f));
            for (int i = 0; i <= 4; i++) {
                int y = (int) (base - (base - haut) * (i / 4.0));
                g2.setColor(Theme.texteSecondaire());
                double v = pas * i;
                g2.drawString(v >= 1000 ? Math.round(v / 1000) + "K" : String.valueOf(Math.round(v)), 0, y + 4);
                g2.setColor(Widgets.alpha(Theme.texteSecondaire(), 60));
                g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{3f, 5f}, 0f));
                g2.drawLine(gauche, y, w, y);
            }
            g2.setStroke(new BasicStroke(1f));
            int n = revenus.length;
            if (n >= 2) {
                double dx = (w - gauche - 8) / (double) (n - 1);
                Path2D aireRose = lissee(patients, gauche, dx, base, haut, sommet, true);
                g2.setPaint(new GradientPaint(0, haut, Widgets.alpha(ROSE, 90), 0, base, Widgets.alpha(ROSE, 0)));
                g2.fill(aireRose);
                Path2D aire = lissee(revenus, gauche, dx, base, haut, sommet, true);
                g2.setPaint(new GradientPaint(0, haut, Widgets.alpha(Theme.accent(), 170), 0, base, Widgets.alpha(Theme.accent(), 8)));
                g2.fill(aire);
                g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(ROSE);
                g2.draw(lissee(patients, gauche, dx, base, haut, sommet, false));
                g2.setColor(Theme.accent());
                g2.draw(lissee(revenus, gauche, dx, base, haut, sommet, false));
                g2.setStroke(new BasicStroke(1f));
                g2.setFont(Widgets.police(11.5f));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(Theme.texteSecondaire());
                for (int i = 0; i < n; i++) {
                    String m = mois[i];
                    int x = (int) (gauche + dx * i);
                    g2.drawString(m, Math.max(0, Math.min(w - fm.stringWidth(m), x - fm.stringWidth(m) / 2)), h - 6);
                }
            }
            g2.dispose();
        }
    }

    // ================================================================== aperçu + jauge

    private JComponent carteApercu() {
        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        JLabel t = titre("Aperçu des rendez-vous");
        deltaRdv.setForeground(Theme.accent());
        JLabel r = petit("<html>Taux de présence sur les 12 derniers mois : rendez-vous honorés, annulés et absences.</html>");
        t.setAlignmentX(LEFT_ALIGNMENT);
        deltaRdv.setAlignmentX(LEFT_ALIGNMENT);
        r.setAlignmentX(LEFT_ALIGNMENT);
        textes.add(t);
        textes.add(deltaRdv);
        textes.add(Box.createVerticalStrut(10));
        textes.add(r);
        JPanel contenu = new JPanel(new BorderLayout(0, 4));
        contenu.setOpaque(false);
        contenu.add(textes, BorderLayout.NORTH);
        contenu.add(cercle, BorderLayout.CENTER);
        return carte(contenu, 280);
    }

    /** Anneau ouvert (270°) avec pastille « validé » au centre et la valeur dessous. */
    private static final class Cercle extends JComponent {
        private double pct;
        private String legende = " ";

        Cercle() {
            setPreferredSize(new Dimension(220, 190));
        }

        void set(double pct, String legende) {
            this.pct = Math.max(0, Math.min(100, pct));
            this.legende = legende;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Widgets.g2(g);
            int w = getWidth();
            int h = getHeight();
            int d = Math.min(w - 40, h - 60);
            int x = (w - d) / 2;
            int y = 8;
            g2.setStroke(new BasicStroke(13f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(Theme.accentDoux());
            g2.draw(new Arc2D.Double(x, y, d, d, 225, -270, Arc2D.OPEN));
            g2.setColor(Theme.accent());
            g2.draw(new Arc2D.Double(x, y, d, d, 225, -270 * pct / 100.0, Arc2D.OPEN));
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = x + d / 2;
            int cy = y + d / 2;
            g2.setColor(ROSE);
            g2.fill(new Ellipse2D.Double(cx - 24, cy - 24, 48, 48));
            g2.setColor(Color.WHITE);
            Path2D coche = new Path2D.Double();
            coche.moveTo(cx - 10, cy);
            coche.lineTo(cx - 3, cy + 7);
            coche.lineTo(cx + 11, cy - 8);
            g2.draw(coche);
            g2.setFont(Widgets.police(11.5f));
            g2.setColor(Theme.texteSecondaire());
            g2.drawString("0%", x + 6, y + d + 6);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("100%", x + d - fm.stringWidth("100%") - 2, y + d + 6);
            String v = Math.round(pct) + "%";
            g2.setFont(Widgets.gras(26f));
            g2.setColor(Theme.texte());
            fm = g2.getFontMetrics();
            g2.drawString(v, (w - fm.stringWidth(v)) / 2, y + d + 18);
            g2.setFont(Widgets.police(12f));
            g2.setColor(Theme.texteSecondaire());
            fm = g2.getFontMetrics();
            g2.drawString(legende, (w - fm.stringWidth(legende)) / 2, y + d + 36);
            g2.dispose();
        }
    }

    // ================================================================== comptes

    private JComponent carteComptes() {
        lignesComptes.setOpaque(false);
        lignesComptes.setLayout(new BoxLayout(lignesComptes, BoxLayout.Y_AXIS));
        JLabel lien = new JLabel("<html><u>Gérer les comptes</u></html>");
        lien.setFont(Widgets.police(13f));
        lien.setForeground(Theme.accent());
        lien.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lien.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                navigation.accept(AppModule.UTILISATEURS, false);
            }
        });
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(titre("Comptes du cabinet"), BorderLayout.WEST);
        haut.add(lien, BorderLayout.EAST);
        haut.setBorder(new EmptyBorder(0, 0, 10, 0));
        JPanel contenu = new JPanel(new BorderLayout());
        contenu.setOpaque(false);
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(lignesComptes, BorderLayout.CENTER);
        return carte(contenu, 280);
    }

    private static JPanel rangee(JComponent a, JComponent b, JComponent c, JComponent d, boolean separateur) {
        JPanel p = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (separateur) {
                    g.setColor(Widgets.alpha(Theme.bordure(), 200));
                    g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                }
            }
        };
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;
        double[] poids = {3.6, 2, 2.4, 0.9};
        JComponent[] cases = {a, b, c, d};
        for (int i = 0; i < 4; i++) {
            // largeur préférée nulle : les colonnes se partagent la place selon les poids, donc restent alignées d'une ligne à l'autre
            cases[i].setPreferredSize(new Dimension(0, cases[i].getPreferredSize().height));
            cases[i].setMinimumSize(new Dimension(0, 0));
            if (i > 0) {
                cases[i].setBorder(new EmptyBorder(0, 8, 0, 0));
            }
            g.gridx = i;
            g.weightx = poids[i];
            p.add(cases[i], g);
        }
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        p.setPreferredSize(new Dimension(300, 56));
        return p;
    }

    private static JLabel entete(String t) {
        JLabel l = new JLabel(t);
        l.setFont(Widgets.police(11f));
        l.setForeground(Theme.texteSecondaire());
        return l;
    }

    private void afficherComptes(List<Utilisateur> comptes) {
        lignesComptes.removeAll();
        JPanel e = rangee(entete("COMPTE"), entete("RÔLE"), entete("DERNIÈRE CONNEXION"), entete("ACTION"), true);
        e.setPreferredSize(new Dimension(300, 30));
        e.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        lignesComptes.add(e);
        int n = 0;
        for (Utilisateur u : comptes) {
            if (n++ == 5) {
                break;
            }
            JPanel identite = new JPanel(new BorderLayout(10, 0));
            identite.setOpaque(false);
            JComponent avatar = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = Widgets.g2(g);
                    g2.setColor(Widgets.pastel(u.getNomComplet()));
                    g2.fillOval(0, 0, 33, 33);
                    g2.setColor(new Color(0x23233A));
                    g2.setFont(Widgets.gras(12f));
                    String ini = Widgets.initiales(u.getNomComplet());
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(ini, (34 - fm.stringWidth(ini)) / 2, 21);
                    g2.dispose();
                }
            };
            avatar.setPreferredSize(new Dimension(34, 34));
            JPanel noms = new JPanel();
            noms.setOpaque(false);
            noms.setLayout(new BoxLayout(noms, BoxLayout.Y_AXIS));
            JLabel nom = new JLabel(u.getNomComplet());
            nom.setFont(Widgets.gras(13.5f));
            nom.setForeground(Theme.texte());
            noms.add(nom);
            noms.add(petit(u.getLogin()));
            identite.add(avatar, BorderLayout.WEST);
            identite.add(noms, BorderLayout.CENTER);

            JPanel role = new JPanel();
            role.setOpaque(false);
            role.setLayout(new BoxLayout(role, BoxLayout.Y_AXIS));
            JLabel r = new JLabel(u.getRole().getLibelle());
            r.setFont(Widgets.police(13f));
            r.setForeground(Theme.texte());
            role.add(r);
            role.add(petit(u.isActif() ? "Actif" : "Désactivé"));

            JLabel connexion = new JLabel(u.getDerniereConnexion() != null ? FORMAT.format(u.getDerniereConnexion()) : "Jamais");
            connexion.setFont(Widgets.police(13f));
            connexion.setForeground(Theme.texte());

            JLabel action = new JLabel("Gérer");
            action.setFont(Widgets.gras(13f));
            action.setForeground(Theme.accent());
            action.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            action.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent ev) {
                    navigation.accept(AppModule.UTILISATEURS, false);
                }
            });
            lignesComptes.add(rangee(identite, role, connexion, action, n < Math.min(5, comptes.size())));
        }
        lignesComptes.revalidate();
        lignesComptes.repaint();
    }

    // ================================================================== colonne de droite : impayés + raccourcis

    private JComponent colonneDroite() {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, GOUTTIERE));
        p.setOpaque(false);
        p.add(carteImpayes());
        p.add(carteRaccourcis());
        return p;
    }

    private JComponent carteImpayes() {
        JPanel carre = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Widgets.g2(g);
                g2.setPaint(new GradientPaint(0, 0, new Color(0xFFA25F), getWidth(), getHeight(), ORANGE));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                setForeground(Color.WHITE);
                new Icones(Icones.Type.ALERTE, 22).paintIcon(this, g2, (getWidth() - 22) / 2, (getHeight() - 22) / 2);
                g2.dispose();
            }
        };
        carre.setOpaque(false);
        carre.setPreferredSize(new Dimension(48, 48));
        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        JLabel l = petit("Impayés à encaisser");
        l.setAlignmentX(LEFT_ALIGNMENT);
        vImpayes.setAlignmentX(LEFT_ALIGNMENT);
        noteImpayes.setAlignmentX(LEFT_ALIGNMENT);
        textes.add(l);
        textes.add(vImpayes);
        textes.add(noteImpayes);
        JPanel haut = new JPanel(new BorderLayout(14, 0));
        haut.setOpaque(false);
        haut.add(carre, BorderLayout.WEST);
        haut.add(textes, BorderLayout.CENTER);
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        contenu.add(haut, BorderLayout.NORTH);
        JLabel desc = petit("<html>Suivez les factures non réglées et enregistrez les paiements depuis la finance.</html>");
        contenu.add(desc, BorderLayout.CENTER);
        Widgets.BoutonPilule b = new Widgets.BoutonPilule("Ouvrir la finance", Icones.Type.FINANCE);
        b.addActionListener(e -> navigation.accept(AppModule.FINANCE, false));
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bas.setOpaque(false);
        bas.add(b);
        contenu.add(bas, BorderLayout.SOUTH);
        return carte(contenu, 140);
    }

    private JComponent carteRaccourcis() {
        JPanel liste = new JPanel(new GridLayout(0, 1, 0, 8));
        liste.setOpaque(false);
        liste.add(raccourci("Nouveau patient", Icones.Type.PLUS, AppModule.PATIENTS, true));
        liste.add(raccourci("Planifier un RDV", Icones.Type.CALENDRIER, AppModule.AGENDA, true));
        liste.add(raccourci("Statistiques détaillées", Icones.Type.STATS, AppModule.STATISTIQUES, false));
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        contenu.add(titre("Raccourcis"), BorderLayout.NORTH);
        contenu.add(liste, BorderLayout.CENTER);
        return carte(contenu, 140);
    }

    private JComponent raccourci(String texte, Icones.Type icone, AppModule cible, boolean dialogue) {
        Widgets.BoutonPilule b = new Widgets.BoutonPilule(texte, icone);
        b.addActionListener(e -> navigation.accept(cible, dialogue));
        return b;
    }

    // ================================================================== chargement

    private static String mad(BigDecimal v) {
        DecimalFormat f = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.FRANCE));
        return f.format(v == null ? BigDecimal.ZERO : v).replace('\u202f', ' ').replace('\u00a0', ' ') + " MAD";
    }

    private void charger() {
        LocalDate aujourdhui = LocalDate.now();
        LocalDate debut = aujourdhui.withDayOfMonth(1).minusMonths(11);

        UiTask.executer(() -> ctx.statistiqueService().rapport(debut, aujourdhui), (Rapport r) -> {
            int n = 12;
            String[] mois = new String[n];
            double[] revenus = new double[n];
            double[] nouveaux = new double[n];
            double maxRev = 0;
            double maxNouv = 0;
            for (int i = 0; i < n; i++) {
                YearMonth m = YearMonth.from(debut).plusMonths(i);
                mois[i] = m.getMonth().getDisplayName(TextStyle.SHORT, Locale.FRENCH).replace(".", "");
                revenus[i] = r.chiffreAffairesParMois().getOrDefault(m, BigDecimal.ZERO).doubleValue();
                nouveaux[i] = r.nouveauxPatientsParMois().getOrDefault(m, 0L);
                maxRev = Math.max(maxRev, revenus[i]);
                maxNouv = Math.max(maxNouv, nouveaux[i]);
            }
            double facteur = maxNouv <= 0 ? 0 : maxRev * 0.6 / maxNouv;
            for (int i = 0; i < n; i++) {
                nouveaux[i] *= facteur;
            }
            courbe.set(mois, revenus, nouveaux);

            double courant = revenus[n - 1];
            double precedent = revenus[n - 2];
            if (precedent <= 0) {
                tEncaisse.set(mad(BigDecimal.valueOf(courant)), "ce mois-ci", Theme.texteSecondaire());
            } else {
                double pct = (courant - precedent) / precedent * 100;
                tEncaisse.set(mad(BigDecimal.valueOf(courant)), String.format(Locale.FRANCE, "%+.0f %% vs mois dernier", pct),
                        pct >= 0 ? new Color(0x5FE0A0) : new Color(0xFF6B7F));
            }
            vImpayes.setText(mad(r.totalImpayes()));
            noteImpayes.setText(r.totalImpayes().signum() == 0 ? "Aucun impayé" : "à recouvrer");
            noteImpayes.setForeground(r.totalImpayes().signum() == 0 ? new Color(0x5FE0A0) : ORANGE);
            double presence = Math.max(0, 100 - r.tauxAnnulation() - r.tauxAbsence());
            cercle.set(r.totalRdv() == 0 ? 0 : presence, "Basé sur " + r.totalRdv() + " rendez-vous");
            deltaRdv.setText(String.format(Locale.FRANCE, "%.0f %% annulés · %.0f %% absents", r.tauxAnnulation(), r.tauxAbsence()));
        }, t -> {
            tEncaisse.set("—", "indisponible", Theme.texteSecondaire());
            vImpayes.setText("—");
        });

        UiTask.executer(() -> ctx.patientService().rechercher("", false), (List<Patient> liste) -> {
            YearMonth ce = YearMonth.from(aujourdhui);
            long nouveaux = liste.stream().map(Patient::getDateCreation)
                    .filter(d -> d != null && YearMonth.from(d).equals(ce)).count();
            tPatients.set(String.valueOf(liste.size()), "+" + nouveaux + " ce mois", new Color(0x5FE0A0));
        }, t -> tPatients.set("—", "indisponible", Theme.texteSecondaire()));

        UiTask.executer(() -> ctx.agendaService().rendezVousSemaine(aujourdhui), (List<RendezVous> semaine) -> {
            long annules = semaine.stream().filter(x -> x.getStatut() == StatutRdv.ANNULE).count();
            tRdv.set(String.valueOf(semaine.size()), annules == 0 ? "aucune annulation" : annules + (annules > 1 ? " annulés" : " annulé"),
                    annules == 0 ? new Color(0x5FE0A0) : new Color(0xFF6B7F));
        }, t -> tRdv.set("—", "indisponible", Theme.texteSecondaire()));

        UiTask.executer(() -> ctx.authService().listerUtilisateurs(), (List<Utilisateur> comptes) -> {
            long actifs = comptes.stream().filter(Utilisateur::isActif).count();
            long dentistes = comptes.stream().filter(u -> u.getRole() == com.dentacare.model.Role.DENTISTE).count();
            tComptes.set(String.valueOf(actifs), dentistes + (dentistes > 1 ? " dentistes" : " dentiste"), Theme.accent());
            afficherComptes(comptes);
        }, t -> tComptes.set("—", "indisponible", Theme.texteSecondaire()));
    }
}
