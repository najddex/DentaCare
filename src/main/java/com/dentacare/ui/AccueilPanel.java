package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.RendezVous;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Permission;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

/** Page d'accueil : salutation et modules accessibles pour le rôle de l'utilisateur. */
final class AccueilPanel extends FondPanel {

    AccueilPanel(AppContext ctx) {
        super(new BorderLayout(0, 24));
        Utilisateur u = ctx.session().getUtilisateur();

        String date = LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(Locale.FRENCH));
        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        ThemedLabel titre = new ThemedLabel("Bonjour, " + u.getNomComplet(), ThemedLabel.Style.TITRE);
        ThemedLabel sousTitre = new ThemedLabel(u.getRole().getLibelle() + "  ·  " + date, ThemedLabel.Style.SOUS_TITRE);
        titre.setAlignmentX(LEFT_ALIGNMENT);
        sousTitre.setAlignmentX(LEFT_ALIGNMENT);
        entete.add(titre);
        entete.add(Box.createVerticalStrut(4));
        entete.add(sousTitre);
        add(entete, BorderLayout.NORTH);

        CardPanel carte = new CardPanel(new BorderLayout(0, 12), 14);
        carte.setBorder(new EmptyBorder(20, 24, 20, 24));
        carte.add(new ThemedLabel("Vos modules", ThemedLabel.Style.SECTION), BorderLayout.NORTH);

        JPanel liste = new JPanel();
        liste.setOpaque(false);
        liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
        for (AppModule m : AppModule.values()) {
            if (m == AppModule.ACCUEIL || !m.accessiblePour(ctx.session())) {
                continue;
            }
            liste.add(ligne(m));
            liste.add(Box.createVerticalStrut(8));
        }
        carte.add(liste, BorderLayout.CENTER);

        JPanel centre = new JPanel(new BorderLayout(0, 16));
        centre.setOpaque(false);
        JPanel haut = new JPanel(new BorderLayout(0, 16));
        haut.setOpaque(false);
        haut.add(chiffres(ctx), BorderLayout.NORTH);
        haut.add(carte, BorderLayout.CENTER);
        centre.add(haut, BorderLayout.NORTH);
        if (ctx.session().peut(Permission.CONSULTER_AGENDA)) {
            centre.add(rdvDuJour(ctx), BorderLayout.CENTER);
        }
        add(centre, BorderLayout.CENTER);
    }

    /** Cartes de chiffres clés : rendez-vous du jour, patients actifs, impayés (selon les droits). */
    private static JPanel chiffres(AppContext ctx) {
        JPanel ligne = new JPanel(new java.awt.GridLayout(1, 0, 14, 0));
        ligne.setOpaque(false);
        if (ctx.session().peut(Permission.CONSULTER_AGENDA)) {
            ThemedLabel v = new ThemedLabel("…", ThemedLabel.Style.TITRE);
            ligne.add(carteChiffre("Rendez-vous aujourd'hui", v));
            UiTask.executer(() -> ctx.agendaService().rendezVousDuJour().size(), n -> v.setText(String.valueOf(n)), t -> v.setText("—"));
        }
        if (ctx.session().peut(Permission.CREER_MODIFIER_PATIENT)) {
            ThemedLabel v = new ThemedLabel("…", ThemedLabel.Style.TITRE);
            ligne.add(carteChiffre("Patients actifs", v));
            UiTask.executer(() -> ctx.patientService().rechercher("", false).size(), n -> v.setText(String.valueOf(n)), t -> v.setText("—"));
        }
        if (ctx.session().peut(Permission.SUIVRE_IMPAYES)) {
            ThemedLabel v = new ThemedLabel("…", ThemedLabel.Style.TITRE);
            ligne.add(carteChiffre("Impayés à encaisser", v));
            UiTask.executer(() -> ctx.financeService().totalImpayes(), m -> v.setText(Formats.montant(m)), t -> v.setText("—"));
        }
        return ligne;
    }

    private static JPanel carteChiffre(String libelle, ThemedLabel valeur) {
        CardPanel c = new CardPanel(new BorderLayout(0, 6), 14);
        c.setBorder(new EmptyBorder(16, 20, 16, 20));
        c.add(new ThemedLabel(libelle.toUpperCase(), ThemedLabel.Style.LIBELLE_CHAMP), BorderLayout.NORTH);
        c.add(valeur, BorderLayout.CENTER);
        return c;
    }

    /** RDV-6 : rendez-vous du jour affichés dès l'ouverture. */
    private static JPanel rdvDuJour(AppContext ctx) {
        CardPanel carte = new CardPanel(new BorderLayout(0, 12), 14);
        carte.setBorder(new EmptyBorder(20, 24, 20, 24));
        carte.add(new ThemedLabel("Rendez-vous du jour", ThemedLabel.Style.SECTION), BorderLayout.NORTH);
        DefaultTableModel modele = Pages.modele("Heure", "Patient", "Dentiste", "Motif", "Statut");
        JTable table = Pages.table(modele);
        Pages.colorer(table, 4, AgendaPanel::couleurStatut);
        JScrollPane defilement = new JScrollPane(table);
        defilement.setBorder(null);
        defilement.getViewport().setOpaque(false);
        carte.add(defilement, BorderLayout.CENTER);
        UiTask.executer(() -> ctx.agendaService().rendezVousDuJour(), liste -> {
            for (RendezVous r : liste) {
                modele.addRow(new Object[]{Formats.heure(r.getDateHeure()), r.getPatient().getNomComplet(),
                        r.getDentiste().getNomComplet(), r.getMotif() == null ? "" : r.getMotif(), r.getStatut().getLibelle()});
            }
            if (liste.isEmpty()) {
                carte.add(new ThemedLabel("Aucun rendez-vous aujourd'hui.", ThemedLabel.Style.SECONDAIRE), BorderLayout.SOUTH);
                carte.revalidate();
            }
        }, t -> carte.add(new ThemedLabel("Rendez-vous indisponibles : " + UiTask.message(t), ThemedLabel.Style.SECONDAIRE), BorderLayout.SOUTH));
        return carte;
    }

    private static JPanel ligne(AppModule m) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(new ThemedLabel(m.getLibelle(), ThemedLabel.Style.SECONDAIRE), BorderLayout.WEST);
        boolean disponible = true;
        JLabel etat = new JLabel(disponible ? "Disponible" : "Prévu au Sprint " + m.getSprint());
        etat.setFont(etat.getFont().deriveFont(Font.BOLD, 12f));
        etat.setForeground(disponible ? Theme.SUCCES : Theme.AVERTISSEMENT);
        p.add(etat, BorderLayout.EAST);
        return p;
    }
}
