package com.dentacare.ui;

import com.dentacare.model.StatutRdv;
import com.dentacare.service.StatistiqueService;
import com.dentacare.service.StatistiqueService.Rapport;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Écran statistique : activité, taux, chiffre d'affaires, impayés, actes fréquents, export CSV (STA-1 à STA-5). */
final class StatistiquesPanel extends FondPanel {

    private final StatistiqueService service;
    private final JTextField debut = new JTextField(9);
    private final JTextField fin = new JTextField(9);
    private final JPanel kpis = new JPanel(new GridLayout(1, 5, 12, 0));
    private final BarChart graphCa = new BarChart();
    private final BarChart graphPatients = new BarChart();
    private final BarChart graphActes = new BarChart();
    private final JButton exporter = new JButton("Exporter en CSV");
    private final javax.swing.JTextArea source = new javax.swing.JTextArea();
    private Rapport dernier;

    StatistiquesPanel(StatistiqueService service) {
        super(new BorderLayout(0, 16));
        this.service = service;
        debut.setText(Formats.date(service.debutParDefaut()));
        fin.setText(Formats.date(service.finParDefaut()));

        JButton appliquer = Pages.principal("Appliquer");
        appliquer.addActionListener(e -> charger());
        exporter.addActionListener(e -> exporter());
        debut.addActionListener(e -> charger());
        fin.addActionListener(e -> charger());
        exporter.setEnabled(false);

        JPanel periode = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        periode.setOpaque(false);
        periode.add(new ThemedLabel("Du", ThemedLabel.Style.LIBELLE_CHAMP));
        periode.add(debut);
        periode.add(new ThemedLabel("AU", ThemedLabel.Style.LIBELLE_CHAMP));
        periode.add(fin);
        periode.add(raccourci("30 j", 30));
        periode.add(raccourci("3 mois", 90));
        periode.add(raccourci("Année", -1));
        periode.add(appliquer);
        periode.add(exporter);
        add(Pages.entete("Statistiques", "Analyse de l'activité du cabinet sur une période", periode), BorderLayout.NORTH);

        kpis.setOpaque(false);
        JPanel graphiques = new JPanel(new GridLayout(1, 3, 12, 0));
        graphiques.setOpaque(false);
        graphiques.add(carteGraphique("Chiffre d'affaires encaissé par mois (MAD)", graphCa));
        graphiques.add(carteGraphique("Nouveaux patients par mois", graphPatients));
        graphiques.add(carteGraphique("Actes les plus facturés (quantité)", graphActes));

        JPanel contenu = new JPanel();
        contenu.setOpaque(false);
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.add(kpis);
        contenu.add(Box.createVerticalStrut(16));
        graphiques.setPreferredSize(new Dimension(100, 300));
        graphiques.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
        contenu.add(graphiques);
        source.setEditable(false);
        source.setOpaque(false);
        source.setLineWrap(true);
        source.setWrapStyleWord(true);
        source.setFocusable(false);
        source.setFont(source.getFont().deriveFont(12f));
        source.setForeground(Theme.texteSecondaire());
        source.setBorder(new EmptyBorder(10, 4, 0, 4));
        source.setAlignmentX(LEFT_ALIGNMENT);
        contenu.add(source);
        JScrollPane defilement = new JScrollPane(contenu);
        defilement.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        defilement.getViewport().setOpaque(false);
        defilement.setOpaque(false);
        add(defilement, BorderLayout.CENTER);
        charger();
    }

    /** Période prédéfinie : n derniers jours, ou -1 = depuis le 1er janvier. Recalcule tout de suite. */
    private JButton raccourci(String texte, int jours) {
        JButton b = new JButton(texte);
        b.addActionListener(e -> {
            LocalDate aujourdhui = LocalDate.now();
            debut.setText(Formats.date(jours < 0 ? aujourdhui.withDayOfYear(1) : aujourdhui.minusDays(jours)));
            fin.setText(Formats.date(aujourdhui));
            charger();
        });
        return b;
    }

    private static JPanel carteGraphique(String titre, BarChart graphique) {
        CardPanel c = new CardPanel(new BorderLayout(0, 8), 14);
        c.setBorder(new EmptyBorder(14, 16, 14, 16));
        c.add(new ThemedLabel(titre, ThemedLabel.Style.SECONDAIRE), BorderLayout.NORTH);
        c.add(graphique, BorderLayout.CENTER);
        return c;
    }

    private static JPanel kpi(String libelle, String valeur) {
        CardPanel c = new CardPanel(new BorderLayout(0, 6), 14);
        c.setBorder(new EmptyBorder(14, 16, 14, 16));
        c.add(new ThemedLabel(libelle.toUpperCase(Locale.ROOT), ThemedLabel.Style.LIBELLE_CHAMP), BorderLayout.NORTH);
        ThemedLabel v = new ThemedLabel(valeur, ThemedLabel.Style.SECTION);
        v.setFont(v.getFont().deriveFont(22f));
        c.add(v, BorderLayout.CENTER);
        return c;
    }

    private void charger() {
        LocalDate d;
        LocalDate f;
        try {
            d = Formats.lireDate(debut.getText(), "La date de début");
            f = Formats.lireDate(fin.getText(), "La date de fin");
        } catch (RuntimeException e) {
            Pages.erreur(this, e);
            return;
        }
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR));
        UiTask.executer(() -> service.rapport(d, f), r -> {
            setCursor(java.awt.Cursor.getDefaultCursor());
            afficher(r);
        }, t -> {
            setCursor(java.awt.Cursor.getDefaultCursor());
            Pages.erreur(this, t);
        });
    }

    private void afficher(Rapport r) {
        dernier = r;
        exporter.setEnabled(true);
        kpis.removeAll();
        kpis.add(kpi("Rendez-vous", String.valueOf(r.totalRdv())));
        kpis.add(kpi("Nouveaux patients", String.valueOf(r.nouveauxPatients())));
        kpis.add(kpi("Annulations / absences", String.format(Locale.FRANCE, "%.1f %% / %.1f %%", r.tauxAnnulation(), r.tauxAbsence())));
        kpis.add(kpi("CA encaissé", Formats.montant(r.chiffreAffairesTotal())));
        kpis.add(kpi("Impayés (total)", Formats.montant(r.totalImpayes())));
        kpis.revalidate();
        kpis.repaint();
        long annules = r.rdvParStatut().getOrDefault(com.dentacare.model.StatutRdv.ANNULE, 0L);
        long absents = r.rdvParStatut().getOrDefault(com.dentacare.model.StatutRdv.ABSENT, 0L);
        source.setText(String.format(Locale.FRANCE,
                "Calculé à %s directement depuis la base, du %s au %s : %d rendez-vous (dont %d annulés, %d absents), %d patients créés, "
                        + "paiements encaissés sur la période. Taux = annulés (ou absents) ÷ total des rendez-vous. "
                        + "Impayés = somme des restes dus de toutes les factures non soldées.",
                java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),
                Formats.date(r.debut()), Formats.date(r.fin()),
                r.totalRdv(), annules, absents, r.nouveauxPatients()));

        Map<String, Double> ca = new LinkedHashMap<>();
        r.chiffreAffairesParMois().forEach((m, v) -> ca.put(mois(m), v.doubleValue()));
        graphCa.setValeurs(ca, "Aucun paiement sur la période");
        Map<String, Double> pat = new LinkedHashMap<>();
        r.nouveauxPatientsParMois().forEach((m, n) -> pat.put(mois(m), n.doubleValue()));
        graphPatients.setValeurs(pat, "Aucun nouveau patient");
        Map<String, Double> actes = new LinkedHashMap<>();
        r.topActes().forEach((a, n) -> actes.put(a.length() > 10 ? a.substring(0, 9) + "…" : a, n.doubleValue()));
        graphActes.setSurlignerMax(true);
        graphActes.setValeurs(actes, "Aucun acte facturé");
    }

    private static String mois(YearMonth m) {
        return String.format("%02d/%02d", m.getMonthValue(), m.getYear() % 100);
    }

    private void exporter() {
        if (dernier == null) {
            return;
        }
        JFileChooser choix = new JFileChooser();
        choix.setSelectedFile(new File("statistiques_" + dernier.debut() + "_" + dernier.fin() + ".csv"));
        if (choix.showSaveDialog(SwingUtilities.getWindowAncestor(this)) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.write(choix.getSelectedFile().toPath(), service.versCsv(dernier).getBytes(StandardCharsets.UTF_8));
            JOptionPane.showMessageDialog(this, "Export enregistré :\n" + choix.getSelectedFile().getAbsolutePath(),
                    "DentaCare", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            Pages.erreur(this, new com.dentacare.exception.ValidationException("Écriture impossible : " + e.getMessage()));
        }
    }
}
