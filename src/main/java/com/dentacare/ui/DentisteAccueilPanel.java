package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.EtatDent;
import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutRdv;
import com.dentacare.service.OdontogrammeService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** Écran d'accueil du dentiste : widgets du jour et odontogramme (numérotation FDI) par patient. */
final class DentisteAccueilPanel extends FondPanel {

    private static final Color[] COULEURS = {new Color(0x6EC6F5), new Color(0xF06464), new Color(0xF5B942),
            new Color(0x5FD39A), new Color(0xA98BF0), new Color(0x4A5563), new Color(0xE66BB5)};
    private static final int[] DENTS = {18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28,
            48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38};

    private record Dent(String etat, String note, int poche, String traitement, String suivi) { }

    private static final Dent SAINE = new Dent("Saine", "", 0, "", "");

    private record Fiche(Patient patient, int actes, Map<Integer, Dent> dents) { }

    private final AppContext ctx;
    private final JPanel liste = colonne();
    private final JLabel resume = new JLabel();
    private final JLabel entete = new JLabel("Choisissez un patient");
    private final JLabel detail = new JLabel("La liste à gauche ouvre sa fiche dentaire.");
    private final OdontogrammePlat schema = new OdontogrammePlat(COULEURS, this::choisir);
    private final JCheckBox carie = new JCheckBox("Carie");
    private final JCheckBox restauration = new JCheckBox("Obturée");
    private final JLabel infoDent = new JLabel();
    private final JLabel plan = new JLabel();
    private final JButton diagnostic = new JButton("Diagnostic");
    private final JButton demarrer = new JButton("Démarrer le plan");
    private final JPanel outils = colonne();
    private Fiche fiche;
    private int choisie;

    DentisteAccueilPanel(AppContext ctx) {
        super(new BorderLayout(20, 14));
        this.ctx = ctx;
        setOpaque(true);
        setBackground(Theme.fond());
        resume.setFont(Theme.semiGras(resume.getFont(), 20f));
        resume.setForeground(Theme.texte());
        entete.setFont(Theme.semiGras(entete.getFont(), 18f));

        JScrollPane gauche = new JScrollPane(liste);
        gauche.setBorder(null);
        gauche.setOpaque(false);
        gauche.getViewport().setOpaque(false);
        gauche.setPreferredSize(new Dimension(250, 0));

        JPanel centre = new JPanel(new BorderLayout(0, 12));
        centre.setBackground(Theme.surface());
        centre.setBorder(new EmptyBorder(18, 20, 18, 20));
        JPanel titre = colonne();
        titre.add(entete);
        titre.add(detail);
        centre.add(titre, BorderLayout.NORTH);
        centre.add(schema, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        for (JComponent c : new JComponent[]{carie, restauration, diagnostic, demarrer}) {
            actions.add(c);
        }
        JPanel legende = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        legende.setOpaque(false);
        for (int i = 1; i < OdontogrammeService.ETATS.size(); i++) {
            JLabel l = new JLabel("● " + OdontogrammeService.ETATS.get(i));
            l.setForeground(COULEURS[i]);
            legende.add(l);
        }
        for (JComponent c : new JComponent[]{legende, infoDent, actions, plan}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            outils.add(c);
            outils.add(Box.createVerticalStrut(8));
        }
        centre.add(outils, BorderLayout.SOUTH);

        diagnostic.addActionListener(e -> modifier(choisie));
        demarrer.addActionListener(e -> demarrerPlan());
        carie.addActionListener(e -> basculer("Carie", carie.isSelected()));
        restauration.addActionListener(e -> basculer("Obturée", restauration.isSelected()));
        actualiserDent();

        add(resume, BorderLayout.NORTH);
        add(gauche, BorderLayout.WEST);
        add(centre, BorderLayout.CENTER);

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
        liste.removeAll();
        List<RendezVous> duJour = tous.stream()
                .filter(r -> r.getDateHeure().toLocalDate().equals(maintenant.toLocalDate())).toList();
        RendezVous prochain = duJour.stream()
                .filter(r -> r.getStatut() != StatutRdv.TERMINE && r.getFin().isAfter(maintenant))
                .findFirst().orElse(null);
        resume.setText(duJour.isEmpty() ? "Aucun rendez-vous aujourd'hui" : duJour.size() + " rendez-vous aujourd'hui"
                + (prochain == null ? "" : " · prochain : " + prochain.getPatient().getNomComplet()));
        if (!duJour.isEmpty()) {
            titreListe("Aujourd'hui");
            duJour.forEach(r -> liste.add(ligne(r, "HH:mm")));
        }
        List<RendezVous> suivants = tous.stream()
                .filter(r -> r.getDateHeure().toLocalDate().isAfter(maintenant.toLocalDate())).limit(4).toList();
        if (!suivants.isEmpty()) {
            titreListe("À venir");
            suivants.forEach(r -> liste.add(ligne(r, "dd/MM HH:mm")));
        }
        titreListe("Tous les patients");
        UiTask.executer(() -> ctx.patientService().rechercher("", false), patients -> {
            for (Patient p : patients) {
                JButton b = new JButton(p.getNomComplet());
                b.setHorizontalAlignment(SwingConstants.LEFT);
                b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
                b.addActionListener(e -> ouvrir(p.getId()));
                liste.add(b);
            }
            liste.revalidate();
        }, t -> Pages.erreur(this, t));
        revalidate();
        repaint();
        if (fiche == null && prochain != null) {
            ouvrir(prochain.getPatient().getId());
        }
    }

    private void titreListe(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.semiGras(l.getFont(), 14f));
        l.setForeground(Theme.texteSecondaire());
        l.setBorder(new EmptyBorder(10, 0, 6, 0));
        liste.add(l);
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
        JComboBox<String> etat = new JComboBox<>(OdontogrammeService.ETATS.toArray(String[]::new));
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
        enregistrer(f, numero, new Dent((String) etat.getSelectedItem(), note.getText(), (Integer) poche.getValue(),
                Objects.toString(traitement.getSelectedItem(), ""), ""));
    }

    private void basculer(String etat, boolean actif) {
        Dent d = fiche.dents().getOrDefault(choisie, SAINE);
        enregistrer(fiche, choisie, new Dent(actif ? etat : "Saine", d.note(), d.poche(), d.traitement(), ""));
    }

    private void enregistrer(Fiche f, int numero, Dent d) {
        UiTask.executer(() -> {
            ctx.odontogrammeService().enregistrer(f.patient().getId(), numero, d.etat(), d.note(), d.poche(),
                    d.traitement());
            return d;
        }, ok -> ouvrir(f.patient().getId()), t -> Pages.erreur(this, t));
    }

    private Map<Integer, Dent> lireDents(long patientId) {
        Map<Integer, Dent> dents = new HashMap<>();
        ctx.odontogrammeService().dents(patientId).forEach((numero, e) -> dents.put(numero, versFiche(e)));
        return dents;
    }

    private static Dent versFiche(EtatDent e) {
        String suivi = e.dentiste() == null ? "" : "Enregistré par " + e.dentiste()
                + (e.maj() == null ? "" : " le " + e.maj().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        return new Dent(e.etat(), Objects.toString(e.note(), ""), e.poche(),
                Objects.toString(e.traitement(), ""), suivi);
    }

    private static JPanel colonne() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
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
        outils.setVisible(fiche != null);
        Map<Integer, Integer> etats = new HashMap<>();
        if (fiche != null) {
            fiche.dents().forEach((n, x) -> etats.put(n, Math.max(0, OdontogrammeService.ETATS.indexOf(x.etat()))));
        }
        schema.montrer(etats, choisie);
        if (fiche == null) {
            return;
        }
        Dent d = fiche.dents().getOrDefault(choisie, SAINE);
        carie.setSelected(d.etat().equals("Carie"));
        restauration.setSelected(d.etat().equals("Obturée"));
        infoDent.setText("<html><b>Dent " + choisie + " · " + d.etat() + "</b> · " + anatomie(choisie)
                + (d.poche() == 0 ? "" : " · poche " + d.poche() + " mm")
                + (d.traitement().isEmpty() ? "" : " · " + echapper(d.traitement()))
                + (d.suivi().isEmpty() ? "" : "<br>" + echapper(d.suivi())) + "</html>");
        infoDent.setToolTipText(d.note().isEmpty() ? null : d.note());
        List<String> aTraiter = new ArrayList<>();
        new TreeMap<>(fiche.dents()).forEach((n, x) -> {
            if (x.etat().equals("Carie") || x.etat().equals("En traitement")) {
                aTraiter.add(n + " (" + x.etat().toLowerCase() + ")");
            }
        });
        plan.setText(aTraiter.isEmpty() ? "Aucune dent à traiter."
                : "<html>À traiter : " + String.join(", ", aTraiter) + "</html>");
        demarrer.setEnabled(fiche.dents().values().stream().anyMatch(x -> x.etat().equals("Carie")));
        revalidate();
    }

    private void demarrerPlan() {
        long id = fiche.patient().getId();
        if (!Pages.confirmer(this, "Passer toutes les caries de ce patient « En traitement » ?", "Démarrer le plan")) {
            return;
        }
        UiTask.executer(() -> ctx.odontogrammeService().demarrerPlan(id), n -> ouvrir(id), t -> Pages.erreur(this, t));
    }

}
