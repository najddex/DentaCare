package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.Facture;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutRdv;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Permission;
import com.dentacare.service.StatistiqueService.Rapport;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

/** Tableau de bord d'accueil : salutation, actions rapides, chiffres clés, finances, présence, actes, frise du jour. */
final class AccueilPanel extends FondPanel {

    private final AppContext ctx;
    private final BiConsumer<AppModule, Boolean> navigation;

    AccueilPanel(AppContext ctx, BiConsumer<AppModule, Boolean> navigation) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.navigation = navigation;

        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.add(entete());
        page.add(Box.createVerticalStrut(20));
        page.add(kpis());
        if (ctx.session().peut(Permission.CONSULTER_STATS)) {
            page.add(Box.createVerticalStrut(16));
            page.add(financier());
        }
        if (ctx.session().peut(Permission.CONSULTER_AGENDA)) {
            page.add(Box.createVerticalStrut(16));
            page.add(frise());
        }
        JScrollPane defilement = new JScrollPane(page);
        defilement.setBorder(null);
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        defilement.getVerticalScrollBar().setUnitIncrement(18);
        add(defilement, BorderLayout.CENTER);
    }

    // ------------------------------------------------------------------ en-tête

    private JPanel entete() {
        Utilisateur u = ctx.session().getUtilisateur();
        String prenom = u.getNomComplet().split("\\s+")[0];
        String date = LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(Locale.FRENCH));

        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        ThemedLabel titre = new ThemedLabel("Bonjour, " + prenom, ThemedLabel.Style.TITRE);
        ThemedLabel sous = new ThemedLabel(majuscule(date) + "  ·  " + u.getRole().getLibelle(), ThemedLabel.Style.SOUS_TITRE);
        titre.setAlignmentX(LEFT_ALIGNMENT);
        sous.setAlignmentX(LEFT_ALIGNMENT);
        titres.add(titre);
        titres.add(Box.createVerticalStrut(4));
        titres.add(sous);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        if (ctx.session().peut(Permission.CREER_MODIFIER_PATIENT)) {
            actions.add(action("Nouveau patient", Icones.Type.PLUS, true, AppModule.PATIENTS, true));
        }
        if (ctx.session().peut(Permission.GERER_RDV)) {
            actions.add(action("Planifier un RDV", Icones.Type.CALENDRIER, false, AppModule.AGENDA, true));
        }
        if (ctx.session().peut(Permission.CONSULTER_STATS)) {
            actions.add(action("Statistiques", Icones.Type.STATS, false, AppModule.STATISTIQUES, false));
        }
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(titres, BorderLayout.WEST);
        p.add(actions, BorderLayout.EAST);
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    private JButton action(String texte, Icones.Type icone, boolean principal, AppModule cible, boolean ouvrirDialogue) {
        JButton b = new JButton(texte, new Icones(icone, 16));
        b.setIconTextGap(8);
        b.setPreferredSize(new Dimension(b.getPreferredSize().width + 12, 42));
        if (principal) {
            b.putClientProperty("JButton.buttonType", "default");
            b.setFont(b.getFont().deriveFont(Font.BOLD));
        }
        b.addActionListener(e -> navigation.accept(cible, ouvrirDialogue));
        return b;
    }

    private static String majuscule(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    // ------------------------------------------------------------------ chiffres clés

    private JPanel kpis() {
        JPanel ligne = new JPanel(new GridLayout(1, 0, 16, 0));
        ligne.setOpaque(false);
        ligne.setAlignmentX(LEFT_ALIGNMENT);
        ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        LocalDate aujourdhui = LocalDate.now();

        if (ctx.session().peut(Permission.CONSULTER_AGENDA)) {
            Kpi k = new Kpi("Rendez-vous cette semaine", Icones.Type.AGENDA);
            ligne.add(k);
            UiTask.executer(() -> ctx.agendaService().rendezVousSemaine(aujourdhui), liste -> {
                k.valeur(String.valueOf(liste.size()));
                long annules = liste.stream().filter(r -> r.getStatut() == StatutRdv.ANNULE).count();
                if (annules > 0) {
                    k.pastille(annules + (annules > 1 ? " annulés" : " annulé"), Theme.ERREUR);
                } else {
                    k.pastille("Aucune annulation", Theme.SUCCES);
                }
                if (frise != null) {
                    frise.set(liste.stream().filter(r -> r.getDateHeure().toLocalDate().equals(aujourdhui)
                            && r.getStatut() != StatutRdv.ANNULE).toList());
                }
                rdvJour = liste.stream().filter(r -> r.getDateHeure().toLocalDate().equals(aujourdhui)).count();
                if (compteurFrise != null) {
                    compteurFrise.setText(rdvJour + (rdvJour > 1 ? " rendez-vous aujourd'hui" : " rendez-vous aujourd'hui"));
                }
            }, t -> k.valeur("—"));
        }
        if (ctx.session().peut(Permission.CREER_MODIFIER_PATIENT)) {
            Kpi k = new Kpi("Patients actifs", Icones.Type.PATIENTS);
            ligne.add(k);
            UiTask.executer(() -> ctx.patientService().rechercher("", false), liste -> {
                k.valeur(String.valueOf(liste.size()));
                YearMonth ce = YearMonth.from(aujourdhui);
                long nouveaux = liste.stream().map(Patient::getDateCreation)
                        .filter(d -> d != null && YearMonth.from(d).equals(ce)).count();
                k.pastille("+" + nouveaux + " ce mois", Theme.SUCCES);
            }, t -> k.valeur("—"));
        }
        if (ctx.session().peut(Permission.CONSULTER_STATS)) {
            Kpi k = new Kpi("Encaissé ce mois", Icones.Type.FINANCE);
            ligne.add(k);
            LocalDate debut = aujourdhui.withDayOfMonth(1);
            LocalDate precedentDebut = debut.minusMonths(1);
            UiTask.executer(() -> new BigDecimal[]{
                    ctx.statistiqueService().rapport(debut, aujourdhui).chiffreAffairesTotal(),
                    ctx.statistiqueService().rapport(precedentDebut, debut.minusDays(1)).chiffreAffairesTotal()}, v -> {
                k.valeur(Formats.montant(v[0]));
                if (v[1].signum() == 0) {
                    k.pastille("Mois précédent : 0", Theme.texteSecondaire());
                } else {
                    BigDecimal pct = v[0].subtract(v[1]).multiply(BigDecimal.valueOf(100)).divide(v[1], 0, RoundingMode.HALF_UP);
                    k.pastille((pct.signum() >= 0 ? "+" : "") + pct + " % vs mois dernier",
                            pct.signum() >= 0 ? Theme.SUCCES : Theme.ERREUR);
                }
            }, t -> k.valeur("—"));
        }
        if (ctx.session().peut(Permission.SUIVRE_IMPAYES)) {
            Kpi k = new Kpi("Impayés à encaisser", Icones.Type.ALERTE);
            ligne.add(k);
            UiTask.executer(() -> ctx.financeService().impayes(), liste -> {
                k.valeur(Formats.montant(liste.stream().map(Facture::getReste).reduce(BigDecimal.ZERO, BigDecimal::add)));
                k.pastille(liste.size() + (liste.size() > 1 ? " factures" : " facture"),
                        liste.isEmpty() ? Theme.SUCCES : Theme.AVERTISSEMENT);
            }, t -> k.valeur("—"));
        }
        return ligne;
    }

    // ------------------------------------------------------------------ finances + présence + actes

    private JPanel financier() {
        LocalDate aujourdhui = LocalDate.now();
        LocalDate debut = aujourdhui.withDayOfMonth(1).minusMonths(5);

        BarChart graphique = new BarChart();
        graphique.setFormat(v -> Math.round(v) + " MAD");
        graphique.setPreferredSize(new Dimension(300, 230));
        ThemedLabel total = new ThemedLabel("…", ThemedLabel.Style.CHIFFRE);
        ThemedLabel detail = new ThemedLabel("Encaissé sur les 6 derniers mois", ThemedLabel.Style.NOTE);

        CardPanel gauche = new CardPanel(new BorderLayout(0, 8), 24);
        gauche.setBorder(new EmptyBorder(20, 24, 18, 24));
        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        ThemedLabel titre = new ThemedLabel("Aperçu financier", ThemedLabel.Style.SECTION);
        titre.setAlignmentX(LEFT_ALIGNMENT);
        total.setAlignmentX(LEFT_ALIGNMENT);
        detail.setAlignmentX(LEFT_ALIGNMENT);
        haut.add(titre);
        haut.add(Box.createVerticalStrut(10));
        haut.add(total);
        haut.add(detail);
        gauche.add(haut, BorderLayout.NORTH);
        gauche.add(graphique, BorderLayout.CENTER);

        RingGauge anneau = new RingGauge();
        anneau.setPreferredSize(new Dimension(140, 140));
        CardPanel presence = new CardPanel(new BorderLayout(0, 6), 24);
        presence.setBorder(new EmptyBorder(20, 24, 18, 24));
        presence.add(new ThemedLabel("Taux de présence", ThemedLabel.Style.SECTION), BorderLayout.NORTH);
        presence.add(anneau, BorderLayout.CENTER);
        ThemedLabel noteAnneau = new ThemedLabel(" ", ThemedLabel.Style.NOTE);
        noteAnneau.setHorizontalAlignment(JLabel.CENTER);
        presence.add(noteAnneau, BorderLayout.SOUTH);

        JPanel actes = new JPanel();
        actes.setOpaque(false);
        actes.setLayout(new BoxLayout(actes, BoxLayout.Y_AXIS));
        CardPanel populaires = new CardPanel(new BorderLayout(0, 10), 24);
        populaires.setBorder(new EmptyBorder(20, 24, 18, 24));
        populaires.add(new ThemedLabel("Actes les plus facturés", ThemedLabel.Style.SECTION), BorderLayout.NORTH);
        populaires.add(actes, BorderLayout.CENTER);

        JPanel droite = new JPanel(new GridLayout(2, 1, 0, 16));
        droite.setOpaque(false);
        droite.add(presence);
        droite.add(populaires);

        JPanel ligne = new JPanel(new GridBagLayout());
        ligne.setOpaque(false);
        ligne.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.weightx = 2;
        g.insets = new Insets(0, 0, 0, 8);
        ligne.add(gauche, g);
        g.gridx = 1;
        g.weightx = 1;
        g.insets = new Insets(0, 8, 0, 0);
        ligne.add(droite, g);
        ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, 480));

        UiTask.executer(() -> ctx.statistiqueService().rapport(debut, aujourdhui), (Rapport r) -> {
            Map<String, Double> mois = new LinkedHashMap<>();
            for (int i = 0; i < 6; i++) {
                YearMonth m = YearMonth.from(debut).plusMonths(i);
                BigDecimal v = r.chiffreAffairesParMois().getOrDefault(m, BigDecimal.ZERO);
                mois.put(Month.of(m.getMonthValue()).getDisplayName(TextStyle.SHORT, Locale.FRENCH).replace(".", ""), v.doubleValue());
            }
            graphique.setValeurs(mois, "Aucun paiement encaissé sur la période");
            total.setText(Formats.montant(r.chiffreAffairesTotal()));
            detail.setText("Encaissé sur 6 mois  ·  Impayés en cours : " + Formats.montant(r.totalImpayes()));

            long tot = r.totalRdv();
            long ok = tot - r.rdvParStatut().getOrDefault(StatutRdv.ANNULE, 0L) - r.rdvParStatut().getOrDefault(StatutRdv.ABSENT, 0L);
            anneau.set(tot == 0 ? 0 : 100.0 * ok / tot, "des rendez-vous");
            noteAnneau.setText(String.format(Locale.FRANCE, "%.0f %% annulés  ·  %.0f %% absents", r.tauxAnnulation(), r.tauxAbsence()));

            actes.removeAll();
            long max = r.topActes().values().stream().mapToLong(Long::longValue).max().orElse(1);
            int n = 0;
            for (Map.Entry<String, Long> e : r.topActes().entrySet()) {
                if (n++ == 4) {
                    break;
                }
                actes.add(ligneActe(e.getKey(), e.getValue(), max));
                actes.add(Box.createVerticalStrut(10));
            }
            if (r.topActes().isEmpty()) {
                actes.add(new ThemedLabel("Aucun acte facturé sur la période.", ThemedLabel.Style.NOTE));
            }
            actes.revalidate();
            actes.repaint();
        }, t -> total.setText("—"));
        return ligne;
    }

    private static JPanel ligneActe(String libelle, long n, long max) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JPanel textes = new JPanel(new BorderLayout());
        textes.setOpaque(false);
        textes.add(new ThemedLabel(libelle, ThemedLabel.Style.SECONDAIRE), BorderLayout.WEST);
        textes.add(new ThemedLabel(n + "×", ThemedLabel.Style.NOTE), BorderLayout.EAST);
        p.add(textes, BorderLayout.NORTH);
        p.add(new Barre((double) n / max), BorderLayout.CENTER);
        return p;
    }

    /** Barre de progression fine arrondie. */
    private static final class Barre extends JComponent {
        private final double part;

        Barre(double part) {
            this.part = part;
            setPreferredSize(new Dimension(100, 8));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.accentDoux());
            g2.fillRoundRect(0, 0, getWidth(), 8, 8, 8);
            g2.setColor(Theme.accent());
            g2.fillRoundRect(0, 0, (int) (getWidth() * part), 8, 8, 8);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ frise du jour

    private TimelineRdv frise;
    private ThemedLabel compteurFrise;
    private long rdvJour;

    private JPanel frise() {
        frise = new TimelineRdv();
        compteurFrise = new ThemedLabel(" ", ThemedLabel.Style.NOTE);
        CardPanel carte = new CardPanel(new BorderLayout(0, 10), 24);
        carte.setBorder(new EmptyBorder(20, 24, 18, 24));
        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        ThemedLabel t = new ThemedLabel("Rendez-vous du jour", ThemedLabel.Style.SECTION);
        t.setAlignmentX(LEFT_ALIGNMENT);
        compteurFrise.setAlignmentX(LEFT_ALIGNMENT);
        titres.add(t);
        titres.add(compteurFrise);
        haut.add(titres, BorderLayout.WEST);
        JButton voir = new JButton("Ouvrir l'agenda");
        voir.addActionListener(e -> navigation.accept(AppModule.AGENDA, false));
        haut.add(voir, BorderLayout.EAST);
        carte.add(haut, BorderLayout.NORTH);
        carte.add(frise, BorderLayout.CENTER);
        carte.setAlignmentX(LEFT_ALIGNMENT);
        return carte;
    }

    // ------------------------------------------------------------------ cartes KPI

    /** Carte de chiffre clé : pastille d'icône, valeur, libellé et pastille de variation. */
    private static final class Kpi extends CardPanel {
        private final ThemedLabel valeur = new ThemedLabel("…", ThemedLabel.Style.CHIFFRE);
        private final Pastille pastille = new Pastille();

        Kpi(String libelle, Icones.Type icone) {
            super(new BorderLayout(0, 10), 24);
            setBorder(new EmptyBorder(18, 20, 16, 20));
            JPanel haut = new JPanel(new BorderLayout());
            haut.setOpaque(false);
            haut.add(new RondIcone(icone), BorderLayout.WEST);
            JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
            droite.setOpaque(false);
            droite.add(pastille);
            haut.add(droite, BorderLayout.EAST);
            add(haut, BorderLayout.NORTH);
            JPanel bas = new JPanel();
            bas.setOpaque(false);
            bas.setLayout(new BoxLayout(bas, BoxLayout.Y_AXIS));
            valeur.setAlignmentX(LEFT_ALIGNMENT);
            ThemedLabel l = new ThemedLabel(libelle, ThemedLabel.Style.NOTE);
            l.setAlignmentX(LEFT_ALIGNMENT);
            bas.add(valeur);
            bas.add(l);
            add(bas, BorderLayout.CENTER);
            pastille.setVisible(false);
        }

        void valeur(String v) {
            valeur.setText(v);
        }

        void pastille(String texte, Color couleur) {
            pastille.regler(texte, couleur);
            pastille.setVisible(true);
        }
    }

    private static final class RondIcone extends JComponent {
        private final Icones icone;

        RondIcone(Icones.Type t) {
            icone = new Icones(t, 22);
            setPreferredSize(new Dimension(44, 44));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.accentDoux());
            g2.fillOval(0, 0, 43, 43);
            setForeground(Theme.accent());
            icone.paintIcon(this, g2, 11, 11);
            g2.dispose();
        }
    }

    /** Petite étiquette arrondie (variation, compteur). */
    private static final class Pastille extends JLabel {
        private Color couleur = Theme.SUCCES;

        void regler(String texte, Color couleur) {
            this.couleur = couleur;
            setText(texte);
            setForeground(couleur);
            setFont(getFont().deriveFont(Font.BOLD, 11.5f));
            setBorder(new EmptyBorder(4, 10, 4, 10));
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(couleur.getRed(), couleur.getGreen(), couleur.getBlue(), 34));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
