package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.Role;
import com.dentacare.model.StatutRdv;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Permission;
import com.dentacare.service.AgendaService;
import com.dentacare.service.StatistiqueService.Rapport;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Écran d'accueil, calqué sur la maquette « Bdentist » : salutation + actions rapides, trois chiffres de la semaine,
 * factures à relancer, aperçu financier, actions rapides, aperçu des patients, rendez-vous du jour et taux d'utilisation.
 * Tous les chiffres viennent des services (rendez-vous, patients, finances) : aucune valeur n'est écrite en dur.
 */
final class AccueilPanel extends FondPanel {

    private static final int GOUTTIERE = 16;

    private final AppContext ctx;
    private final BiConsumer<AppModule, Boolean> navigation;

    private final ChiffreSemaine cRdv = new ChiffreSemaine("RDV cette semaine", Icones.Type.CALENDRIER);
    private final ChiffreSemaine cAnnules = new ChiffreSemaine("RDV annulés", Icones.Type.ANNULE);
    private final ChiffreSemaine cTermines = new ChiffreSemaine("Soins réalisés", Icones.Type.SOINS);
    private final Widgets.FriseJour frise = new Widgets.FriseJour();
    private final Widgets.AnneauStat anneauPlanning = new Widgets.AnneauStat(Icones.Type.AGENDA, "Planning");
    private final Widgets.AnneauStat anneauPresence = new Widgets.AnneauStat(Icones.Type.PATIENTS, "Présence");
    private final Widgets.AnneauStat anneauEncaisse = new Widgets.AnneauStat(Icones.Type.FINANCE, "Encaissement");
    private final Widgets.GraphiqueFinance graphique = new Widgets.GraphiqueFinance();
    private final Widgets.Delta variationMois = new Widgets.Delta("…", true);
    private final JLabel vEncaisse = valeur("…");
    private final JLabel vImpayes = valeur("…");
    private final JLabel vFacture = valeur("…");
    private final Widgets.BarreSegmentee segments = new Widgets.BarreSegmentee("Soignés", "Récurrents", "Nouveaux");
    private final StatPatients sTotal = new StatPatients("Total patients");
    private final StatPatients sSoignes = new StatPatients("Soignés");
    private final StatPatients sRecurrents = new StatPatients("Récurrents");
    private final StatPatients sNouveaux = new StatPatients("Nouveaux");
    private final JLabel sousTitreFrise = new JLabel(" ");

    AccueilPanel(AppContext ctx, BiConsumer<AppModule, Boolean> navigation) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.navigation = navigation;

        Page page = new Page();
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridx = 0;
        g.weightx = 1;

        g.gridy = 0;
        g.weighty = 0;
        g.insets = new Insets(0, 0, GOUTTIERE, 0);
        page.add(ligneEntete(), g);

        g.gridy = 1;
        g.weighty = 1.0;
        page.add(ligne(new double[]{36, 64, 27}, aRelancer(), financier(), actionsRapides()), g);

        g.gridy = 2;
        g.insets = new Insets(0, 0, 0, 0);
        page.add(ligne(new double[]{52, 42, 27}, patients(), rendezVous(), utilisation()), g);

        JScrollPane defilement = new JScrollPane(page);
        defilement.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        defilement.getVerticalScrollBar().setUnitIncrement(18);
        add(defilement, BorderLayout.CENTER);

        chargerSemaine();
        chargerFinances();
        chargerPatients();
    }

    // ================================================================== structure

    /** Page défilante qui épouse la largeur de la fenêtre (et sa hauteur quand elle suffit). */
    static final class Page extends JPanel implements Scrollable {
        Page() {
            super(new GridBagLayout());
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return 120;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            Container parent = getParent();
            return parent instanceof JViewport vp && vp.getHeight() > getPreferredSize().height;
        }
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
        CardPanel c = new CardPanel(new BorderLayout(), 36) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(Math.max(200, d.width), Math.max(hautMin, d.height));
            }
        };
        c.setBorder(new EmptyBorder(22, 26, 20, 26));
        c.add(contenu, BorderLayout.CENTER);
        c.setMinimumSize(new Dimension(120, hautMin));
        return c;
    }

    private static JLabel titre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Widgets.police(19f));
        l.setForeground(Theme.texte());
        return l;
    }

    private static JLabel valeur(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Widgets.police(30f));
        l.setForeground(Theme.texte());
        return l;
    }

    private static JLabel note(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Widgets.police(12.5f));
        l.setForeground(Theme.texteSecondaire());
        return l;
    }

    // ================================================================== en-tête

    private JComponent ligneEntete() {
        JPanel p = new JPanel(new BorderLayout(GOUTTIERE, 0));
        p.setOpaque(false);
        p.add(entete(), BorderLayout.WEST);
        p.add(chiffresSemaine(), BorderLayout.CENTER);
        return p;
    }

    private JComponent entete() {
        Utilisateur u = ctx.session().getUtilisateur();
        String prenom = u.getNomComplet().split("\\s+")[0];
        String civilite = u.getRole() == Role.DENTISTE ? "Dr " : "";
        JLabel titre = new JLabel("Bon retour, " + civilite + prenom + " !");
        titre.setFont(Widgets.police(40f));
        titre.setForeground(Theme.texte());

        LocalDate d = LocalDate.now();
        String jourSemaine = d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.FRENCH);
        jourSemaine = jourSemaine.substring(0, 1).toUpperCase(Locale.FRENCH) + jourSemaine.substring(1);
        String mois = d.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(new Widgets.ChipDate(String.valueOf(d.getDayOfMonth()), jourSemaine + ",", mois));
        if (ctx.session().peut(Permission.CREER_MODIFIER_PATIENT)) {
            actions.add(bouton("Nouveau patient", Icones.Type.PLUS, AppModule.PATIENTS, true));
        }
        if (ctx.session().peut(Permission.GERER_RDV)) {
            actions.add(bouton("Planifier un RDV", Icones.Type.CALENDRIER, AppModule.AGENDA, true));
        }
        if (ctx.session().peut(Permission.CONSULTER_STATS)) {
            actions.add(bouton("Télécharger rapport", Icones.Type.TELECHARGER, AppModule.STATISTIQUES, false));
        }

        JPanel p = new JPanel(new BorderLayout(0, 0));
        p.setOpaque(false);
        p.add(titre, BorderLayout.NORTH);
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(actions, BorderLayout.SOUTH);
        p.add(bas, BorderLayout.CENTER);
        return p;
    }

    private JComponent bouton(String texte, Icones.Type icone, AppModule cible, boolean dialogue) {
        Widgets.BoutonPilule b = new Widgets.BoutonPilule(texte, icone);
        b.addActionListener(e -> navigation.accept(cible, dialogue));
        return b;
    }

    private JComponent chiffresSemaine() {
        JPanel p = new JPanel(new GridLayout(1, 3, GOUTTIERE, 0));
        p.setOpaque(false);
        p.add(cRdv);
        p.add(cAnnules);
        p.add(cTermines);
        p.setPreferredSize(new Dimension(400, 140));
        return p;
    }

    /** Carte de chiffre : icône à contour fin en haut à droite, grand nombre et libellé en bas. */
    private static final class ChiffreSemaine extends CardPanel {
        private final JLabel nombre = new JLabel("…");

        ChiffreSemaine(String libelle, Icones.Type icone) {
            super(new BorderLayout(), 36);
            setBorder(new EmptyBorder(16, 22, 16, 18));
            JPanel haut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            haut.setOpaque(false);
            haut.add(new Widgets.RondIcone(icone));
            add(haut, BorderLayout.NORTH);
            nombre.setFont(Widgets.police(38f));
            nombre.setForeground(Theme.texte());
            JPanel bas = new JPanel();
            bas.setOpaque(false);
            bas.setLayout(new BoxLayout(bas, BoxLayout.Y_AXIS));
            nombre.setAlignmentX(LEFT_ALIGNMENT);
            JLabel l = note(libelle);
            l.setAlignmentX(LEFT_ALIGNMENT);
            bas.add(nombre);
            bas.add(l);
            add(bas, BorderLayout.SOUTH);
        }

        void valeur(String v) {
            nombre.setText(v);
        }
    }

    // ================================================================== satisfaction

    /** Factures encore dues, de la plus élevée à la plus basse : de vraies données, issues de FinanceService.impayes(). */
    private JComponent aRelancer() {
        if (!ctx.session().peut(Permission.SUIVRE_IMPAYES)) {
            return indisponible("Factures à relancer");
        }
        JLabel total = valeur("…");
        JLabel sous = note(" ");
        JPanel liste = new JPanel();
        liste.setOpaque(false);
        liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));

        JLabel lien = new JLabel("<html><u>Ouvrir la finance</u></html>");
        lien.setFont(Widgets.police(13f));
        lien.setForeground(Theme.accent());
        lien.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lien.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                navigation.accept(AppModule.FINANCE, false);
            }
        });
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(titre("Factures à relancer"), BorderLayout.WEST);
        haut.add(lien, BorderLayout.EAST);

        JPanel chiffres = new JPanel();
        chiffres.setOpaque(false);
        chiffres.setLayout(new BoxLayout(chiffres, BoxLayout.Y_AXIS));
        total.setAlignmentX(LEFT_ALIGNMENT);
        sous.setAlignmentX(LEFT_ALIGNMENT);
        chiffres.add(total);
        chiffres.add(sous);
        chiffres.add(Box.createVerticalStrut(10));

        JPanel centre = new JPanel(new BorderLayout(0, 4));
        centre.setOpaque(false);
        centre.add(chiffres, BorderLayout.NORTH);
        centre.add(liste, BorderLayout.CENTER);

        UiTask.executer(() -> ctx.financeService().impayes(), (List<com.dentacare.model.Facture> factures) -> {
            BigDecimal du = factures.stream().map(com.dentacare.model.Facture::getReste).reduce(BigDecimal.ZERO, BigDecimal::add);
            total.setText(mad(du));
            sous.setText(factures.isEmpty() ? "Tout est à jour" : factures.size() + (factures.size() > 1 ? " factures non soldées" : " facture non soldée"));
            liste.removeAll();
            factures.stream()
                    .sorted((x, y) -> y.getReste().compareTo(x.getReste()))
                    .limit(4)
                    .forEach(x -> {
                        JPanel l = new JPanel(new BorderLayout(8, 0));
                        l.setOpaque(false);
                        l.setBorder(new EmptyBorder(3, 0, 3, 0));
                        JLabel nom = note(x.getPatient().getNomComplet() + "  ·  " + x.getNumero());
                        nom.setForeground(Theme.texte());
                        JLabel montant = note(mad(x.getReste()));
                        montant.setForeground(Theme.accent());
                        l.add(nom, BorderLayout.CENTER);
                        l.add(montant, BorderLayout.EAST);
                        l.setAlignmentX(LEFT_ALIGNMENT);
                        liste.add(l);
                    });
            liste.revalidate();
            liste.repaint();
        }, t -> {
            total.setText("—");
            sous.setText("indisponible");
        });

        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(centre, BorderLayout.CENTER);
        return carte(contenu, 292);
    }

    // ================================================================== aperçu financier

    private JComponent financier() {
        if (!ctx.session().peut(Permission.CONSULTER_STATS)) {
            return indisponible("Aperçu financier");
        }
        LocalDate debut = LocalDate.now().withDayOfMonth(1).minusMonths(5);
        JLabel periode = new JLabel(abrege(debut.getMonth()) + " - " + abrege(LocalDate.now().getMonth()) + "  ▾");
        periode.setFont(Widgets.police(13f));
        periode.setForeground(Theme.texte());
        periode.setBorder(new EmptyBorder(7, 16, 7, 16));
        JPanel pilule = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Widgets.g2(g);
                g2.setColor(Widgets.alpha(Theme.texteSecondaire(), 90));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.dispose();
            }
        };
        pilule.setOpaque(false);
        pilule.add(periode);

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        gauche.setOpaque(false);
        gauche.add(titre("Aperçu financier"));
        gauche.add(Box.createHorizontalStrut(10));
        gauche.add(variationMois);
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(gauche, BorderLayout.WEST);
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        droite.setOpaque(false);
        droite.add(pilule);
        haut.add(droite, BorderLayout.EAST);

        JPanel colonne = new JPanel();
        colonne.setOpaque(false);
        colonne.setLayout(new BoxLayout(colonne, BoxLayout.Y_AXIS));
        colonne.setBorder(new EmptyBorder(12, 0, 0, 24));
        ajouterValeur(colonne, vEncaisse, "Encaissé (6 mois)");
        colonne.add(Box.createVerticalStrut(14));
        ajouterValeur(colonne, vImpayes, "Impayés en cours");
        colonne.add(Box.createVerticalStrut(14));
        ajouterValeur(colonne, vFacture, "Total facturé");

        JPanel corps = new JPanel(new BorderLayout());
        corps.setOpaque(false);
        corps.add(colonne, BorderLayout.WEST);
        corps.add(graphique, BorderLayout.CENTER);

        JPanel contenu = new JPanel(new BorderLayout(0, 6));
        contenu.setOpaque(false);
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(corps, BorderLayout.CENTER);
        return carte(contenu, 292);
    }

    private static void ajouterValeur(JPanel colonne, JLabel v, String libelle) {
        v.setAlignmentX(LEFT_ALIGNMENT);
        JLabel l = note(libelle);
        l.setAlignmentX(LEFT_ALIGNMENT);
        colonne.add(v);
        colonne.add(l);
    }

    private static String abrege(Month m) {
        return m.getDisplayName(TextStyle.SHORT, Locale.FRENCH).replace(".", "");
    }

    private static String mad(BigDecimal v) {
        DecimalFormat f = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.FRANCE));
        return f.format(v == null ? BigDecimal.ZERO : v).replace('\u202f', ' ').replace('\u00a0', ' ') + " MAD";
    }

    private void chargerFinances() {
        if (!ctx.session().peut(Permission.CONSULTER_STATS)) {
            anneauEncaisse.set(0, false);
            return;
        }
        LocalDate aujourdhui = LocalDate.now();
        LocalDate debut = aujourdhui.withDayOfMonth(1).minusMonths(5);
        UiTask.executer(() -> ctx.statistiqueService().rapport(debut, aujourdhui), (Rapport r) -> {
            String[] mois = new String[6];
            double[] valeurs = new double[6];
            for (int i = 0; i < 6; i++) {
                YearMonth m = YearMonth.from(debut).plusMonths(i);
                mois[i] = abrege(m.getMonth());
                valeurs[i] = r.chiffreAffairesParMois().getOrDefault(m, BigDecimal.ZERO).doubleValue();
            }
            graphique.set(mois, valeurs, mad(BigDecimal.valueOf(valeurs[5])));
            vEncaisse.setText(mad(r.chiffreAffairesTotal()));
            vImpayes.setText(mad(r.totalImpayes()));
            BigDecimal facture = r.chiffreAffairesTotal().add(r.totalImpayes());
            vFacture.setText(mad(facture));
            double precedent = valeurs[4];
            double courant = valeurs[5];
            if (precedent <= 0) {
                variationMois.set("ce mois", courant >= 0);
            } else {
                double pct = (courant - precedent) / precedent * 100;
                variationMois.set(String.format(Locale.FRANCE, "%+.1f %% ce mois", pct), pct >= 0);
            }
            anneauEncaisse.set(facture.signum() == 0 ? 0
                    : r.chiffreAffairesTotal().multiply(BigDecimal.valueOf(100)).divide(facture, 2, RoundingMode.HALF_UP).doubleValue(), true);
        }, t -> {
            vEncaisse.setText("—");
            vImpayes.setText("—");
            vFacture.setText("—");
            variationMois.set("indisponible", false);
        });
    }

    // ================================================================== assistant vocal

    /** Raccourcis réels, filtrés selon les permissions du rôle connecté. */
    private JComponent actionsRapides() {
        JPanel boutons = new JPanel(new GridLayout(0, 1, 0, 10));
        boutons.setOpaque(false);
        if (ctx.session().peut(Permission.CREER_MODIFIER_PATIENT)) {
            boutons.add(bouton("Nouveau patient", Icones.Type.PLUS, AppModule.PATIENTS, true));
        }
        if (ctx.session().peut(Permission.GERER_RDV)) {
            boutons.add(bouton("Planifier un RDV", Icones.Type.CALENDRIER, AppModule.AGENDA, true));
        }
        if (ctx.session().peut(Permission.CONSULTER_AGENDA)) {
            boutons.add(bouton("Ouvrir l'agenda", Icones.Type.AGENDA, AppModule.AGENDA, false));
        }
        if (ctx.session().peut(Permission.FACTURER)) {
            boutons.add(bouton("Facturer", Icones.Type.FINANCE, AppModule.FINANCE, false));
        }
        JPanel contenu = new JPanel(new BorderLayout(0, 14));
        contenu.setOpaque(false);
        contenu.add(titre("Actions rapides"), BorderLayout.NORTH);
        contenu.add(boutons, BorderLayout.CENTER);
        CardPanel c = carte(contenu, 292);
        c.setPreferredSize(new Dimension(200, 292));
        return c;
    }

    // ================================================================== patients

    private JComponent patients() {
        if (!ctx.session().peut(Permission.CREER_MODIFIER_PATIENT)) {
            return indisponible("Aperçu des patients");
        }
        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.add(sTotal);
        stats.add(sSoignes);
        stats.add(sRecurrents);
        stats.add(sNouveaux);

        JPanel contenu = new JPanel(new BorderLayout(0, 8));
        contenu.setOpaque(false);
        JPanel haut = new JPanel(new BorderLayout(0, 4));
        haut.setOpaque(false);
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titre("Aperçu des patients"), BorderLayout.WEST);
        JLabel lien = new JLabel("<html><u>Voir les patients</u></html>");
        lien.setFont(Widgets.police(13f));
        lien.setForeground(Theme.accent());
        lien.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lien.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                navigation.accept(AppModule.PATIENTS, false);
            }
        });
        entete.add(lien, BorderLayout.EAST);
        haut.add(entete, BorderLayout.NORTH);
        haut.add(segments, BorderLayout.CENTER);
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(stats, BorderLayout.CENTER);
        CardPanel c = carte(contenu, 292);
        c.setBorder(new EmptyBorder(22, 22, 18, 18));
        return c;
    }

    /** Une colonne : pile d'avatars, grand nombre, libellé et pastille de variation. */
    private final class StatPatients extends JPanel {
        private final Widgets.AvatarPile avatars = new Widgets.AvatarPile(() -> navigation.accept(AppModule.PATIENTS, false));
        private final JLabel nombre = valeur("…");
        private final Widgets.Delta delta = new Widgets.Delta("…", true);

        StatPatients(String libelle) {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            avatars.setAlignmentX(LEFT_ALIGNMENT);
            nombre.setFont(Widgets.police(34f));
            nombre.setAlignmentX(LEFT_ALIGNMENT);
            JLabel l = note(libelle);
            l.setFont(Widgets.police(12f));
            l.setAlignmentX(LEFT_ALIGNMENT);
            delta.setAlignmentX(LEFT_ALIGNMENT);
            avatars.setMaximumSize(new Dimension(92, 36));
            add(avatars);
            add(Box.createVerticalStrut(4));
            add(nombre);
            add(l);
            add(Box.createVerticalStrut(6));
            add(delta);
            add(Box.createVerticalGlue());
        }

        void set(int n, String variation, boolean positive, List<String> noms) {
            nombre.setText(String.valueOf(n));
            delta.set(variation, positive);
            avatars.set(noms);
        }
    }

    /** Résultat de l'analyse des patients (calculée hors du thread d'interface). */
    private record VuePatients(int total, int nouveauxSemaine,
                               int soignes, int soignesPrec, int recurrents, int recurrentsPrec, int nouveaux, int nouveauxPrec,
                               int segSoignes, int segRecurrents, int segNouveaux,
                               List<String> nomsTotal, List<String> nomsSoignes, List<String> nomsRecurrents, List<String> nomsNouveaux) {
    }

    private void chargerPatients() {
        if (!ctx.session().peut(Permission.CREER_MODIFIER_PATIENT)) {
            return;
        }
        boolean agenda = ctx.session().peut(Permission.CONSULTER_AGENDA);
        LocalDate aujourdhui = LocalDate.now();
        UiTask.executer(() -> analyserPatients(agenda, aujourdhui), v -> {
            sTotal.set(v.total(), "+" + v.nouveauxSemaine() + " cette sem.", true, v.nomsTotal());
            sSoignes.set(v.soignes(), variation(v.soignes(), v.soignesPrec()), v.soignes() >= v.soignesPrec(), v.nomsSoignes());
            sRecurrents.set(v.recurrents(), variation(v.recurrents(), v.recurrentsPrec()), v.recurrents() >= v.recurrentsPrec(), v.nomsRecurrents());
            sNouveaux.set(v.nouveaux(), variation(v.nouveaux(), v.nouveauxPrec()), v.nouveaux() >= v.nouveauxPrec(), v.nomsNouveaux());
            segments.set(v.segSoignes(), v.segRecurrents(), v.segNouveaux());
        }, t -> sTotal.set(0, "indisponible", false, List.of()));
    }

    private static String variation(int courant, int precedent) {
        int d = courant - precedent;
        return (d >= 0 ? "+" : "") + d + " vs S-1";
    }

    private VuePatients analyserPatients(boolean agenda, LocalDate aujourdhui) {
        List<Patient> tous = ctx.patientService().rechercher("", false);
        LocalDate lundi = AgendaService.lundi(aujourdhui);
        List<List<RendezVous>> semaines = new ArrayList<>();
        Map<Long, Integer> nbRdv = new HashMap<>();
        for (int k = 0; k < 4; k++) {
            List<RendezVous> s = agenda ? ctx.agendaService().rendezVousSemaine(aujourdhui.minusWeeks(k)) : List.of();
            semaines.add(s);
            for (RendezVous r : s) {
                if (r.getStatut() != StatutRdv.ANNULE) {
                    nbRdv.merge(r.getPatient().getId(), 1, Integer::sum);
                }
            }
        }
        Map<Long, Patient> parId = new HashMap<>();
        tous.forEach(p -> parId.put(p.getId(), p));

        Set<Long> soignes4 = new HashSet<>();
        Set<Long> recurrents4 = new HashSet<>();
        for (List<RendezVous> s : semaines) {
            for (RendezVous r : s) {
                if (r.getStatut() == StatutRdv.TERMINE) {
                    soignes4.add(r.getPatient().getId());
                }
            }
        }
        nbRdv.forEach((id, n) -> {
            if (n >= 2) {
                recurrents4.add(id);
            }
        });
        YearMonth ce = YearMonth.from(aujourdhui);
        Set<Long> nouveauxMois = new HashSet<>();
        for (Patient p : tous) {
            if (p.getDateCreation() != null && YearMonth.from(p.getDateCreation()).equals(ce)) {
                nouveauxMois.add(p.getId());
            }
        }
        int[] soignesSem = new int[2];
        int[] recSem = new int[2];
        int[] nouvSem = new int[2];
        for (int k = 0; k < 2; k++) {
            Set<Long> s1 = new HashSet<>();
            Set<Long> s2 = new HashSet<>();
            for (RendezVous r : semaines.get(k)) {
                if (r.getStatut() == StatutRdv.TERMINE) {
                    s1.add(r.getPatient().getId());
                }
                if (r.getStatut() != StatutRdv.ANNULE && recurrents4.contains(r.getPatient().getId())) {
                    s2.add(r.getPatient().getId());
                }
            }
            soignesSem[k] = s1.size();
            recSem[k] = s2.size();
            LocalDate debutSem = lundi.minusWeeks(k);
            LocalDate finSem = debutSem.plusDays(6);
            int n = 0;
            for (Patient p : tous) {
                LocalDate c = p.getDateCreation();
                if (c != null && !c.isBefore(debutSem) && !c.isAfter(finSem)) {
                    n++;
                }
            }
            nouvSem[k] = n;
        }
        return new VuePatients(tous.size(), nouvSem[0], soignesSem[0], soignesSem[1], recSem[0], recSem[1], nouvSem[0], nouvSem[1],
                soignes4.size(), recurrents4.size(), nouveauxMois.size(),
                noms(tous.stream().map(Patient::getId).toList(), parId), noms(new ArrayList<>(soignes4), parId),
                noms(new ArrayList<>(recurrents4), parId), noms(new ArrayList<>(nouveauxMois), parId));
    }

    private static List<String> noms(List<Long> ids, Map<Long, Patient> parId) {
        List<String> res = new ArrayList<>();
        for (Long id : ids) {
            Patient p = parId.get(id);
            if (p != null) {
                res.add(p.getNomComplet());
            }
            if (res.size() == 3) {
                break;
            }
        }
        return res;
    }

    // ================================================================== rendez-vous

    private JComponent rendezVous() {
        if (!ctx.session().peut(Permission.CONSULTER_AGENDA)) {
            return indisponible("Rendez-vous à venir");
        }
        sousTitreFrise.setFont(Widgets.police(12.5f));
        sousTitreFrise.setForeground(Theme.texteSecondaire());
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.add(titre("Rendez-vous à venir"), BorderLayout.WEST);
        haut.add(sousTitreFrise, BorderLayout.EAST);
        JPanel contenu = new JPanel(new BorderLayout(0, 6));
        contenu.setOpaque(false);
        contenu.add(haut, BorderLayout.NORTH);
        contenu.add(frise, BorderLayout.CENTER);
        return carte(contenu, 292);
    }

    // ================================================================== utilisation

    private JComponent utilisation() {
        JPanel anneaux = new JPanel(new GridLayout(1, 3, 4, 0));
        anneaux.setOpaque(false);
        anneaux.add(anneauPlanning);
        anneaux.add(anneauPresence);
        anneaux.add(anneauEncaisse);
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        contenu.add(titre("Utilisation aujourd'hui"), BorderLayout.NORTH);
        contenu.add(anneaux, BorderLayout.CENTER);
        CardPanel c = carte(contenu, 292);
        c.setBorder(new EmptyBorder(22, 18, 16, 18));
        return c;
    }

    // ================================================================== semaine : chiffres, frise, anneaux

    private void chargerSemaine() {
        if (!ctx.session().peut(Permission.CONSULTER_AGENDA)) {
            cRdv.valeur("—");
            cAnnules.valeur("—");
            cTermines.valeur("—");
            anneauPlanning.set(0, false);
            anneauPresence.set(0, false);
            return;
        }
        LocalDate aujourdhui = LocalDate.now();
        UiTask.executer(() -> {
            List<RendezVous> semaine = ctx.agendaService().rendezVousSemaine(aujourdhui);
            int dentistes = 1;
            try {
                dentistes = Math.max(1, ctx.agendaService().dentistes().size());
            } catch (RuntimeException ignoree) {
                // rôle sans accès à la liste des dentistes : on suppose un seul praticien
            }
            return new Semaine(semaine, dentistes);
        }, s -> {
            List<RendezVous> semaine = s.rdvs();
            long annules = semaine.stream().filter(r -> r.getStatut() == StatutRdv.ANNULE).count();
            long absents = semaine.stream().filter(r -> r.getStatut() == StatutRdv.ABSENT).count();
            long termines = semaine.stream().filter(r -> r.getStatut() == StatutRdv.TERMINE).count();
            cRdv.valeur(String.valueOf(semaine.size()));
            cAnnules.valeur(String.valueOf(annules));
            cTermines.valeur(String.valueOf(termines));

            List<RendezVous> jour = semaine.stream()
                    .filter(r -> r.getDateHeure().toLocalDate().equals(aujourdhui) && r.getStatut() != StatutRdv.ANNULE).toList();
            frise.set(jour);
            sousTitreFrise.setText(jour.size() + " RDV aujourd'hui");

            long minutes = jour.stream().mapToLong(RendezVous::getDureeMinutes).sum();
            long capacite = (long) (AgendaService.FERMETURE.toSecondOfDay() - AgendaService.OUVERTURE.toSecondOfDay()) / 60 * s.dentistes();
            anneauPlanning.set(capacite == 0 ? 0 : 100.0 * minutes / capacite, true);
            anneauPresence.set(semaine.isEmpty() ? 0 : 100.0 * (semaine.size() - annules - absents) / semaine.size(), true);
        }, t -> {
            cRdv.valeur("—");
            cAnnules.valeur("—");
            cTermines.valeur("—");
        });
    }

    private record Semaine(List<RendezVous> rdvs, int dentistes) {
    }

    // ================================================================== carte « indisponible »

    private JComponent indisponible(String titre) {
        JPanel contenu = new JPanel(new BorderLayout());
        contenu.setOpaque(false);
        contenu.add(titre(titre), BorderLayout.NORTH);
        JLabel l = note("Non disponible pour votre rôle");
        l.setHorizontalAlignment(SwingConstants.CENTER);
        contenu.add(l, BorderLayout.CENTER);
        return carte(contenu, 292);
    }
}
