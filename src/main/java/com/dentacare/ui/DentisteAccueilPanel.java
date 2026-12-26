package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutRdv;
import com.dentacare.util.ConnectionManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** Tableau de bord du dentiste : widgets du jour et odontogramme (numérotation FDI) par patient. */
final class DentisteAccueilPanel extends FondPanel {

    private static final String[] ETATS = {"Saine", "Carie", "En traitement", "Obturée", "Couronne", "Absente", "Dévitalisée"};
    private static final Color[] COULEURS = {new Color(0x6EC6F5), new Color(0xF06464), new Color(0xF5B942),
            new Color(0x5FD39A), new Color(0xA98BF0), new Color(0x4A5563), new Color(0xE66BB5)};
    private static final int[] DENTS = {18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28,
            48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38};

    private record Dent(String etat, String note, int poche, String traitement, String suivi) { }

    private static final Dent SAINE = new Dent("Saine", "", 0, "", "");
    private static final Color NUIT = new Color(0x151C26);
    private static final Color CYAN = new Color(0x22E5EE);

    private record Fiche(Patient patient, int actes, Map<Integer, Dent> dents) { }

    private final AppContext ctx;
    private final JPanel chiffres = new JPanel(new GridLayout(1, 4, 12, 0));
    private final JPanel planning = colonne();
    private final JPanel suivis = colonne();
    private final JPanel recents = colonne();
    private final JLabel entete = new JLabel("Aucun patient sélectionné");
    private final JLabel detail = new JLabel("Cliquez sur un rendez-vous pour ouvrir la fiche.");
    private final Odontogramme3D schema = new Odontogramme3D(this::choisir);
    private final OdontoVue.Courbe courbe = new OdontoVue.Courbe();
    private final OdontoVue.Interrupteur carie = new OdontoVue.Interrupteur();
    private final OdontoVue.Interrupteur restauration = new OdontoVue.Interrupteur();
    private final JLabel numeroDent = new JLabel();
    private final JLabel identite = new JLabel();
    private Fiche fiche;
    private int choisie;
    private final OdontoVue.Anatomie coupe = new OdontoVue.Anatomie();
    private final JLabel infoDent = new JLabel();
    private final JLabel plan = new JLabel();
    private final JButton diagnostic = new OdontoVue.Bouton("Ajouter un diagnostic", false);
    private final JButton demarrer = new OdontoVue.Bouton("Démarrer le plan", true);

    DentisteAccueilPanel(AppContext ctx) {
        super(new BorderLayout(12, 12));
        this.ctx = ctx;
        chiffres.setOpaque(false);

        JPanel centre = new JPanel(new BorderLayout(0, 8));
        centre.setBackground(OdontoVue.PANNEAU);
        centre.setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel titre = colonne();
        entete.setFont(Theme.semiGras(entete.getFont(), 17f));
        titre.add(entete);
        titre.add(detail);
        centre.add(titre, BorderLayout.NORTH);
        centre.add(schema, BorderLayout.CENTER);
        JPanel legende = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        legende.setOpaque(false);
        for (int i = 0; i < ETATS.length; i++) {
            JLabel l = new JLabel("● " + ETATS[i]);
            l.setForeground(COULEURS[i]);
            legende.add(l);
        }
        centre.add(legende, BorderLayout.SOUTH);

        JPanel gauche = new JPanel(new GridLayout(3, 1, 0, 12));
        gauche.setOpaque(false);
        gauche.add(carte("Planning du jour", planning));
        gauche.add(carte("Prochains suivis", suivis));
        gauche.add(carte("Consultés récemment", recents));
        gauche.setPreferredSize(new Dimension(230, 0));

        JPanel droite = new JPanel(new BorderLayout(0, 8));
        droite.setBackground(OdontoVue.PANNEAU);
        droite.setBorder(new EmptyBorder(10, 12, 10, 12));
        droite.setPreferredSize(new Dimension(300, 0));
        for (JLabel l : new JLabel[]{numeroDent, infoDent, plan, identite, entete, detail}) {
            l.setForeground(Color.WHITE);
        }
        numeroDent.setForeground(OdontoVue.CYAN);
        plan.setVerticalAlignment(SwingConstants.TOP);
        JPanel haut = colonne();
        haut.add(rangee(numeroDent, null));
        haut.add(rangee(coupe, null));
        haut.add(rangee(new JLabel("Carie"), carie));
        haut.add(rangee(infoDent, courbe));
        haut.add(rangee(new JLabel("Restauration (obturation)"), restauration));
        haut.add(rangee(identite, null));
        JPanel boutons = new JPanel(new GridLayout(1, 2, 6, 0));
        boutons.setOpaque(false);
        boutons.add(diagnostic);
        boutons.add(demarrer);
        diagnostic.setText("Diagnostic");
        JScrollPane listePlan = new JScrollPane(plan);
        listePlan.setBorder(null);
        listePlan.setOpaque(false);
        listePlan.getViewport().setOpaque(false);
        droite.add(haut, BorderLayout.NORTH);
        droite.add(listePlan, BorderLayout.CENTER);
        droite.add(boutons, BorderLayout.SOUTH);
        diagnostic.addActionListener(e -> modifier(choisie));
        demarrer.addActionListener(e -> demarrerPlan());
        carie.addActionListener(e -> basculer("Carie", carie.isSelected()));
        restauration.addActionListener(e -> basculer("Obturée", restauration.isSelected()));
        actualiserDent();

        add(chiffres, BorderLayout.NORTH);
        add(gauche, BorderLayout.WEST);
        add(centre, BorderLayout.CENTER);
        add(droite, BorderLayout.EAST);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                charger();
            }
        });
        charger();
    }

    private void charger() {
        long moi = ctx.session().getUtilisateur().getId();
        UiTask.executer(() -> {
            List<RendezVous> tous = new ArrayList<>();
            for (int s = -1; s <= 1; s++) {
                for (RendezVous r : ctx.agendaService().rendezVousSemaine(LocalDate.now().plusWeeks(s))) {
                    if (r.getDentiste().getId() == moi && r.getStatut() != StatutRdv.ANNULE) {
                        tous.add(r);
                    }
                }
            }
            tous.sort(Comparator.comparing(RendezVous::getDateHeure));
            return tous;
        }, this::afficher, t -> Pages.erreur(this, t));
    }

    private void afficher(List<RendezVous> tous) {
        LocalDateTime maintenant = LocalDateTime.now();
        LocalDate jour = maintenant.toLocalDate();
        planning.removeAll();
        suivis.removeAll();
        recents.removeAll();
        int duJour = 0;
        int attente = 0;
        int termines = 0;
        RendezVous prochain = null;
        for (RendezVous r : tous) {
            LocalDate d = r.getDateHeure().toLocalDate();
            boolean aVenir = r.getStatut() == StatutRdv.PLANIFIE || r.getStatut() == StatutRdv.CONFIRME;
            if (d.equals(jour)) {
                duJour++;
                planning.add(ligne(r, "HH:mm"));
                if (r.getStatut() == StatutRdv.TERMINE) {
                    termines++;
                }
                if (r.getStatut() == StatutRdv.CONFIRME && !r.getDateHeure().isAfter(maintenant)) {
                    attente++;
                }
                if (prochain == null && aVenir && r.getFin().isAfter(maintenant)) {
                    prochain = r;
                }
            } else if (d.isAfter(jour) && aVenir && suivis.getComponentCount() < 6) {
                suivis.add(ligne(r, "dd/MM HH:mm"));
            }
        }
        Set<Long> vus = new HashSet<>();
        for (int i = tous.size() - 1; i >= 0 && vus.size() < 6; i--) {
            RendezVous r = tous.get(i);
            if (r.getStatut() == StatutRdv.TERMINE && vus.add(r.getPatient().getId())) {
                recents.add(ligne(r, "dd/MM"));
            }
        }
        for (JPanel p : new JPanel[]{planning, suivis, recents}) {
            if (p.getComponentCount() == 0) {
                JLabel vide = new JLabel("Rien à afficher");
                vide.setForeground(Color.LIGHT_GRAY);
                p.add(vide);
            }
        }
        chiffres.removeAll();
        chiffres.add(chiffre("Rendez-vous du jour", String.valueOf(duJour)));
        chiffres.add(chiffre("Prochain patient", prochain == null ? "Aucun" : prochain.getPatient().getNomComplet()));
        chiffres.add(chiffre("En attente (confirmés, heure atteinte)", String.valueOf(attente)));
        chiffres.add(chiffre("Terminés aujourd'hui", String.valueOf(termines)));
        revalidate();
        repaint();
        RendezVous premier = prochain != null ? prochain
                : tous.stream().filter(r -> r.getDateHeure().toLocalDate().equals(jour)).findFirst().orElse(null);
        if (fiche == null && premier != null) {
            ouvrir(premier.getPatient().getId());
        }
    }

    private void ouvrir(long patientId) {
        UiTask.executer(() -> {
            var dossier = ctx.patientService().dossier(patientId);
            return new Fiche(dossier.patient(), dossier.actes().size(), lireDents(patientId));
        }, f -> {
            try {
            if (fiche == null || fiche.patient().getId() != f.patient().getId()) {
                choisie = new TreeMap<>(f.dents()).entrySet().stream()
                        .filter(e -> !e.getValue().etat().equals("Saine")).map(Map.Entry::getKey).findFirst().orElse(16);
            }
            fiche = f;
            Patient p = f.patient();
            entete.setText(p.getNomComplet() + " · " + p.getNumeroDossier() + " · "
                    + age(p) + " ans");
            identite.setText("<html>Patient : <b>" + echapper(p.getNomComplet()) + "</b><br>Dossier "
                    + p.getNumeroDossier() + "  |  " + age(p) + " ans</html>");
            String antecedents = p.getAntecedents() == null || p.getAntecedents().isBlank()
                    ? "non renseignés" : p.getAntecedents();
            long enCours = f.dents().values().stream()
                    .filter(d -> d.etat().equals("Carie") || d.etat().equals("En traitement")).count();
            detail.setText("Antécédents : " + antecedents + "   |   Actes réalisés : " + f.actes()
                    + "   |   Dents à traiter : " + enCours);
            detail.setToolTipText(antecedents);
            actualiserDent();
            } catch (RuntimeException ex) {
                ex.printStackTrace();
                Pages.erreur(this, ex);
            }
        }, t -> Pages.erreur(this, t));
    }

    private static String couper(String s) {
        return s.strip().substring(0, Math.min(40, s.strip().length()));
    }

    private static String anatomie(int n) {
        String[] noms = {"Incisive centrale", "Incisive latérale", "Canine", "Première prémolaire",
                "Deuxième prémolaire", "Première molaire", "Deuxième molaire", "Troisième molaire"};
        int q = n / 10;
        return noms[n % 10 - 1] + (q <= 2 ? " supérieure " : " inférieure ") + (q == 1 || q == 4 ? "droite" : "gauche")
                + ", " + Odontogramme3D.racines(n) + " racine(s)";
    }

    private static String age(Patient p) {
        return p.getDateNaissance() == null ? "?"
                : String.valueOf(Period.between(p.getDateNaissance(), LocalDate.now()).getYears());
    }

    private void modifier(int numero) {
        Fiche f = fiche;
        Dent actuelle = f.dents().getOrDefault(numero, SAINE);
        JComboBox<String> etat = new JComboBox<>(ETATS);
        etat.setSelectedItem(actuelle.etat());
        JTextArea note = new JTextArea(actuelle.note(), 4, 28);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        JSpinner poche = new JSpinner(new SpinnerNumberModel(actuelle.poche(), 0, 15, 1));
        JComboBox<String> traitement = new JComboBox<>(new String[]{"", "Obturation", "Traitement canalaire",
                "Pose d'une couronne", "Extraction", "Implant", "Détartrage", "Surveillance"});
        traitement.setEditable(true);
        traitement.setSelectedItem(actuelle.traitement());
        Object[] champs = {"Diagnostic", etat, "Traitement (40 caractères max.)", traitement, "Poche parodontale en mm (0 = non mesurée)", poche, "Note clinique (500 caractères max.)", new JScrollPane(note)};
        if (JOptionPane.showConfirmDialog(this, champs, "Dent " + numero, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String texte = note.getText().strip();
        enregistrer(f, numero, new Dent((String) etat.getSelectedItem(),
                texte.substring(0, Math.min(500, texte.length())), (Integer) poche.getValue(),
                couper(Objects.toString(traitement.getSelectedItem(), "")), ""));
    }

    private void basculer(String etat, boolean actif) {
        Dent d = fiche.dents().getOrDefault(choisie, SAINE);
        enregistrer(fiche, choisie, new Dent(actif ? etat : "Saine", d.note(), d.poche(), d.traitement(), ""));
    }

    private void enregistrer(Fiche f, int numero, Dent nouvelle) {
        UiTask.executer(() -> {
            try (Connection c = ConnectionManager.getInstance().getConnection();
                 PreparedStatement s = c.prepareStatement("INSERT INTO etat_dent (patient_id, dent, etat, note, poche, traitement, dentiste_id, maj) "
                         + "VALUES (?,?,?,?,?,?,?,NOW()) ON DUPLICATE KEY UPDATE etat = VALUES(etat), note = VALUES(note), "
                         + "poche = VALUES(poche), traitement = VALUES(traitement), dentiste_id = VALUES(dentiste_id), maj = NOW()")) {
                s.setLong(1, f.patient().getId());
                s.setInt(2, numero);
                s.setString(3, nouvelle.etat());
                s.setString(4, nouvelle.note());
                s.setInt(5, nouvelle.poche());
                s.setString(6, nouvelle.traitement());
                s.setLong(7, ctx.session().getUtilisateur().getId());
                s.executeUpdate();
            }
            return nouvelle;
        }, d -> ouvrir(f.patient().getId()), t -> Pages.erreur(this, t));
    }

    private static Map<Integer, Dent> lireDents(long patientId) throws SQLException {
        Map<Integer, Dent> dents = new HashMap<>();
        try (Connection c = ConnectionManager.getInstance().getConnection()) {
            try (Statement s = c.createStatement()) {
                s.execute("CREATE TABLE IF NOT EXISTS etat_dent (patient_id BIGINT NOT NULL, dent INT NOT NULL, "
                        + "etat VARCHAR(20) NOT NULL, note VARCHAR(500), PRIMARY KEY (patient_id, dent), "
                        + "FOREIGN KEY (patient_id) REFERENCES patient (id))");
            }
            try (Statement s = c.createStatement()) {
                s.execute("ALTER TABLE etat_dent ADD COLUMN poche INT NOT NULL DEFAULT 0");
            } catch (SQLException e) {
                if (e.getErrorCode() != 1060) { // 1060 : la colonne existe déjà
                    throw e;
                }
            }
            for (String colonne : new String[]{"traitement VARCHAR(40)", "dentiste_id BIGINT", "maj DATETIME"}) {
                try (Statement s = c.createStatement()) {
                    s.execute("ALTER TABLE etat_dent ADD COLUMN " + colonne);
                } catch (SQLException e) {
                    if (e.getErrorCode() != 1060) {
                        throw e;
                    }
                }
            }
            try (PreparedStatement s = c.prepareStatement("SELECT e.dent, e.etat, e.note, e.poche, e.traitement, "
                    + "u.nom_complet, DATE_FORMAT(e.maj, '%d/%m/%Y') FROM etat_dent e "
                    + "LEFT JOIN utilisateur u ON u.id = e.dentiste_id WHERE e.patient_id = ?")) {
                s.setLong(1, patientId);
                try (ResultSet r = s.executeQuery()) {
                    while (r.next()) {
                        dents.put(r.getInt(1), new Dent(r.getString(2), Objects.toString(r.getString(3), ""), r.getInt(4),
                                Objects.toString(r.getString(5), ""), r.getString(6) == null ? ""
                                : "Enregistré par " + r.getString(6) + " le " + r.getString(7)));
                    }
                }
            }
        }
        return dents;
    }

    private static JPanel rangee(JComponent gauche, JComponent droite) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(3, 0, 3, 0));
        if (gauche instanceof JLabel && gauche.getForeground() != OdontoVue.CYAN) {
            gauche.setForeground(Color.WHITE);
        }
        p.add(gauche, BorderLayout.CENTER);
        if (droite != null) {
            p.add(droite, BorderLayout.EAST);
        }
        return p;
    }

    private static JPanel colonne() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    private static JComponent carte(String titre, JPanel contenu) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(OdontoVue.PANNEAU);
        p.setBorder(new EmptyBorder(12, 12, 12, 12));
        JLabel l = new JLabel(titre);
        l.setFont(Theme.semiGras(l.getFont(), 15f));
        l.setForeground(Color.WHITE);
        JScrollPane defilement = new JScrollPane(contenu);
        defilement.setBorder(null);
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        p.add(l, BorderLayout.NORTH);
        p.add(defilement, BorderLayout.CENTER);
        return p;
    }

    private static JComponent chiffre(String libelle, String valeur) {
        JPanel p = colonne();
        p.setOpaque(true);
        p.setBackground(OdontoVue.PANNEAU);
        p.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel v = new JLabel(valeur);
        v.setFont(Theme.semiGras(v.getFont(), 22f));
        v.setForeground(OdontoVue.CYAN);
        JLabel l = new JLabel(libelle);
        l.setForeground(Color.LIGHT_GRAY);
        p.add(l);
        p.add(v);
        return p;
    }

    private JComponent ligne(RendezVous r, String format) {
        JButton b = new JButton("<html><b>" + r.getDateHeure().format(DateTimeFormatter.ofPattern(format)) + "</b>  "
                + echapper(r.getPatient().getNomComplet()) + "<br>" + echapper(Objects.toString(r.getMotif(), "")) + "</html>");
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        b.addActionListener(e -> ouvrir(r.getPatient().getId()));
        return b;
    }

    private static String echapper(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;");
    }

    private void choisir(int numero) {
        if (fiche != null) {
            choisie = numero;
            actualiserDent();
        }
    }

    private void actualiserDent() {
        Dent d = fiche == null ? SAINE : fiche.dents().getOrDefault(choisie, SAINE);
        boolean actif = fiche != null && choisie != 0;
        diagnostic.setEnabled(actif);
        carie.setEnabled(actif);
        restauration.setEnabled(actif);
        carie.setSelected(d.etat().equals("Carie"));
        restauration.setSelected(d.etat().equals("Obturée"));
        numeroDent.setText(actif ? "Carte anatomique  #" + choisie + "  (" + d.etat() + ")" : "Carte anatomique");
        infoDent.setText("<html><div style='width:120px'>" + (actif ? anatomie(choisie) + "<br>" : "")
                + "Poche : " + (d.poche() == 0 ? "non mesurée" : d.poche() + " mm")
                + (d.traitement().isEmpty() ? "" : "<br>Traitement : " + echapper(d.traitement()))
                + (d.suivi().isEmpty() ? "" : "<br>" + echapper(d.suivi())) + "</div></html>");
        infoDent.setToolTipText(d.note().isEmpty() ? null : d.note());
        Map<Integer, Integer> etats = new HashMap<>();
        int[] mm = new int[8];
        if (fiche != null) {
            fiche.dents().forEach((n, x) -> {
                etats.put(n, Math.max(0, Arrays.asList(ETATS).indexOf(x.etat())));
                if (n / 10 == choisie / 10) {
                    mm[n % 10 - 1] = x.poche();
                }
            });
        }
        courbe.montrer(mm);
        schema.montrer(etats, choisie);
        coupe.montrer(etats.getOrDefault(choisie, 0));
        StringBuilder liste = new StringBuilder("<html><b>Plan de traitement</b><br>");
        boolean caries = false;
        int lignes = 0;
        if (fiche != null) {
            for (var e : new TreeMap<>(fiche.dents()).entrySet()) {
                String etat = e.getValue().etat();
                if (etat.equals("Carie") || etat.equals("En traitement")) {
                    liste.append("Dent ").append(e.getKey()).append(etat.equals("Carie")
                            ? " : carie à soigner<br>" : " : traitement en cours<br>");
                    caries |= etat.equals("Carie");
                    lignes++;
                }
            }
        }
        plan.setText(lignes == 0 ? liste + "Aucune dent à traiter.</html>" : liste + "</html>");
        demarrer.setEnabled(caries);
    }

    private void demarrerPlan() {
        long id = fiche.patient().getId();
        if (!Pages.confirmer(this, "Passer toutes les caries de ce patient « En traitement » ?", "Démarrer le plan")) {
            return;
        }
        UiTask.executer(() -> {
            try (Connection c = ConnectionManager.getInstance().getConnection();
                 PreparedStatement s = c.prepareStatement(
                         "UPDATE etat_dent SET etat = 'En traitement' WHERE patient_id = ? AND etat = 'Carie'")) {
                s.setLong(1, id);
                return s.executeUpdate();
            }
        }, n -> ouvrir(id), t -> Pages.erreur(this, t));
    }

}
