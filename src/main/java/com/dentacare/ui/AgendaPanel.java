package com.dentacare.ui;

import com.dentacare.model.Patient;
import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutRdv;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;
import com.dentacare.service.AgendaService;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Agenda : vue jour / semaine, planification, changement de statut, actes réalisés (RDV-1 à RDV-5, FIN-2). */
final class AgendaPanel extends FondPanel {

    private final AgendaService service;
    private final Session session;
    private final DefaultTableModel modele = Pages.modele("Date", "Heure", "Fin", "Patient", "Dentiste", "Motif", "Statut");
    private final JTable table = Pages.table(modele, "Aucun rendez-vous sur cette période.");
    private final ThemedLabel libelleJour = new ThemedLabel("", ThemedLabel.Style.SECTION);
    private final JToggleButton vueJour = new JToggleButton("Jour", true);
    private final JToggleButton vueSemaine = new JToggleButton("Semaine");
    private final JButton modifier = new JButton("Modifier");
    private final JButton confirmer = new JButton("Confirmer");
    private final JButton terminer = new JButton("Terminer");
    private final JButton absent = new JButton("Absent");
    private final JButton annuler = new JButton("Annuler");
    private final JButton actes = new JButton("Actes réalisés");
    private LocalDate jour = LocalDate.now();
    private final AgendaCalendrier calendrier = new AgendaCalendrier(i -> table.setRowSelectionInterval(i, i));
    private List<RendezVous> donnees = new ArrayList<>();

    AgendaPanel(AgendaService service, Session session) {
        super(new BorderLayout(0, 16));
        this.service = service;
        this.session = session;

        JButton nouveau = Pages.principal("+ Nouveau rendez-vous");
        nouveau.addActionListener(e -> nouveauRdv());
        nouveau.setVisible(session.peut(Permission.GERER_RDV));
        modifier.addActionListener(e -> modifierRdv());
        confirmer.addActionListener(e -> statut(StatutRdv.CONFIRME));
        terminer.addActionListener(e -> statut(StatutRdv.TERMINE));
        absent.addActionListener(e -> statut(StatutRdv.ABSENT));
        annuler.addActionListener(e -> annulerRdv());
        actes.addActionListener(e -> saisirActes());
        actes.setVisible(session.peut(Permission.SAISIR_ACTES));
        for (JButton b : new JButton[]{modifier, confirmer, terminer, absent, annuler}) {
            b.setVisible(session.peut(Permission.GERER_RDV));
        }
        boolean dentiste = session.getUtilisateur().getRole() == com.dentacare.model.Role.DENTISTE;
        add(Pages.entete(dentiste ? "Mes rendez-vous" : "Agenda", "Lundi au samedi, 08:00 – 17:00",
                Pages.rangee(nouveau)), BorderLayout.NORTH);

        JButton precedent = new JButton(new Icones(Icones.Type.CHEVRON_G, 16));
        JButton suivant = new JButton(new Icones(Icones.Type.CHEVRON_D, 16));
        JButton aujourdhui = new JButton("Aujourd'hui");
        precedent.addActionListener(e -> deplacer(-1));
        suivant.addActionListener(e -> deplacer(1));
        aujourdhui.addActionListener(e -> {
            jour = LocalDate.now();
            charger();
        });
        ButtonGroup groupe = new ButtonGroup();
        groupe.add(vueJour);
        groupe.add(vueSemaine);
        vueSemaine.setSelected(true);
        vueJour.addActionListener(e -> charger());
        vueSemaine.addActionListener(e -> charger());

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        navigation.setOpaque(false);
        navigation.add(precedent);
        navigation.add(aujourdhui);
        navigation.add(suivant);
        navigation.add(vueJour);
        navigation.add(vueSemaine);
        navigation.add(javax.swing.Box.createHorizontalStrut(8));
        navigation.add(libelleJour);

        JPanel centre = new JPanel(new BorderLayout(0, 12));
        centre.setOpaque(false);
        // deux lignes : navigation dans le temps, puis actions sur le rendez-vous sélectionné
        JPanel actionsRdv = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionsRdv.setOpaque(false);
        for (JButton b : new JButton[]{actes, modifier, confirmer, terminer, absent, annuler}) {
            actionsRdv.add(b);
        }
        JPanel barre = new JPanel();
        barre.setOpaque(false);
        barre.setLayout(new javax.swing.BoxLayout(barre, javax.swing.BoxLayout.Y_AXIS));
        navigation.setAlignmentX(LEFT_ALIGNMENT);
        actionsRdv.setAlignmentX(LEFT_ALIGNMENT);
        barre.add(navigation);
        barre.add(javax.swing.Box.createVerticalStrut(10));
        barre.add(actionsRdv);
        centre.add(barre, BorderLayout.NORTH);
        centre.add(calendrier, BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);

        Pages.colorer(table, 6, AgendaPanel::couleurStatut);
        table.getSelectionModel().addListSelectionListener(e -> actualiserBoutons());
        actualiserBoutons();
        charger();
    }

    static Color couleurStatut(String libelle) {
        if (StatutRdv.CONFIRME.getLibelle().equals(libelle)) {
            return Theme.succes();
        } else if (StatutRdv.ANNULE.getLibelle().equals(libelle)) {
            return Theme.erreur();
        } else if (StatutRdv.ABSENT.getLibelle().equals(libelle)) {
            return Theme.avertissement();
        } else if (StatutRdv.TERMINE.getLibelle().equals(libelle)) {
            return Theme.texteSecondaire();
        }
        return new Color(0x2F80ED);
    }

    private boolean semaine() {
        return vueSemaine.isSelected();
    }

    private void deplacer(int sens) {
        jour = jour.plusDays(semaine() ? 7L * sens : sens);
        charger();
    }

    private void charger() {
        boolean modeSemaine = semaine();
        LocalDate j = jour;
        DateTimeFormatter f = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(Locale.FRENCH);
        libelleJour.setText(modeSemaine
                ? "Semaine du " + AgendaService.lundi(j).format(Formats.DATE) + " au "
                + AgendaService.lundi(j).plusDays(6).format(Formats.DATE)
                : j.format(f));
        UiTask.executer(() -> modeSemaine ? service.rendezVousSemaine(j) : service.rendezVousDuJour(j), liste -> {
            donnees = session.getUtilisateur().getRole() != com.dentacare.model.Role.DENTISTE ? liste
                    : liste.stream().filter(r -> r.getDentiste().getId() == session.getUtilisateur().getId()).toList();
            modele.setRowCount(0);
            for (RendezVous r : donnees) {
                modele.addRow(new Object[]{r.getDateHeure().toLocalDate().format(DateTimeFormatter.ofPattern("EEE dd/MM", Locale.FRENCH)),
                        Formats.heure(r.getDateHeure()), Formats.heure(r.getFin()), r.getPatient().getNomComplet(),
                        r.getDentiste().getNomComplet(), r.getMotif() == null ? "" : r.getMotif(), r.getStatut().getLibelle()});
            }
            calendrier.montrer(donnees, modeSemaine ? AgendaService.lundi(j) : j, modeSemaine ? 6 : 1);
            actualiserBoutons();
        }, t -> Pages.erreur(this, t));
    }

    private RendezVous selection() {
        int l = table.getSelectedRow();
        return l >= 0 && l < donnees.size() ? donnees.get(table.convertRowIndexToModel(l)) : null;
    }

    private void actualiserBoutons() {
        RendezVous r = selection();
        // boutons toujours actifs : le clic explique pourquoi une action n'est pas possible (voir verifier)
    }

    /** Sélection obligatoire ; si {@code ouvert}, le RDV doit encore être planifié/confirmé. Sinon un message explique. */
    private RendezVous verifier(boolean ouvert) {
        RendezVous r = selection();
        if (r == null) {
            Toast.indice(this, "Sélectionnez d'abord un rendez-vous dans le calendrier");
            return null;
        }
        if (ouvert && r.getStatut() != StatutRdv.PLANIFIE && r.getStatut() != StatutRdv.CONFIRME) {
            Toast.indice(this, "Impossible : ce rendez-vous est déjà « " + r.getStatut().getLibelle().toLowerCase() + " »");
            return null;
        }
        return r;
    }

    // ------------------------------------------------------------------ actions

    void nouveauRdv() {
        ouvrirDialogue(null);
    }

    private void modifierRdv() {
        RendezVous r = verifier(true);
        if (r != null) {
            ouvrirDialogue(r);
        }
    }

    private void ouvrirDialogue(RendezVous existant) {
        UiTask.executer(() -> new Object[]{service.patientsDisponibles(), service.dentistes()}, donneesDialogue -> {
            @SuppressWarnings("unchecked")
            List<Patient> patients = (List<Patient>) donneesDialogue[0];
            @SuppressWarnings("unchecked")
            List<Utilisateur> dentistes = (List<Utilisateur>) donneesDialogue[1];
            if (patients.isEmpty()) {
                Pages.erreur(this, new com.dentacare.exception.ValidationException("Aucun patient : créez d'abord un dossier dans « Patients »."));
                return;
            }
            Utilisateur moi = session.getUtilisateur();
            RdvDialog d = new RdvDialog(SwingUtilities.getWindowAncestor(this), service, patients, dentistes, existant, jour, moi);
            d.setVisible(true);
            if (d.isEnregistre()) {
                charger();
                Toast.succes(this, existant == null ? "Rendez-vous planifié" : "Rendez-vous modifié");
            }
        }, t -> Pages.erreur(this, t));
    }

    private void annulerRdv() {
        RendezVous r = verifier(true);
        if (r != null && Pages.confirmer(this, "Annuler le rendez-vous de " + r.getPatient().getNomComplet() + " ? Le créneau sera libéré.", "Annuler le rendez-vous")) {
            statut(StatutRdv.ANNULE);
        }
    }

    private void statut(StatutRdv nouveau) {
        RendezVous r = verifier(true);
        if (r == null) {
            return;
        }
        if (nouveau == StatutRdv.CONFIRME && r.getStatut() != StatutRdv.PLANIFIE) {
            Toast.indice(this, "Ce rendez-vous est déjà confirmé");
            return;
        }
        UiTask.executer(() -> service.changerStatut(r.getId(), nouveau), x -> {
            charger();
            Toast.succes(this, "Statut : " + nouveau.getLibelle());
        }, t -> Pages.erreur(this, t));
    }

    private void saisirActes() {
        RendezVous r = selection();
        if (r == null) {
            Toast.indice(this, "Sélectionnez d'abord un rendez-vous dans le calendrier");
            return;
        }
        if (r.getStatut() == StatutRdv.ANNULE || r.getStatut() == StatutRdv.ABSENT) {
            Toast.indice(this, "Aucun acte à saisir : rendez-vous " + r.getStatut().getLibelle().toLowerCase());
            return;
        }
        UiTask.executer(service::catalogue, catalogue ->
                new ActesRdvDialog(SwingUtilities.getWindowAncestor(this), service, r, catalogue).setVisible(true),
                t -> Pages.erreur(this, t));
    }
}
