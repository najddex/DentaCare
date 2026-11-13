package com.dentacare.ui;

import com.dentacare.AppContext;
import com.dentacare.model.Utilisateur;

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

        JPanel centre = new JPanel(new BorderLayout());
        centre.setOpaque(false);
        centre.add(carte, BorderLayout.NORTH);
        add(centre, BorderLayout.CENTER);
    }

    private static JPanel ligne(AppModule m) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(new ThemedLabel(m.getLibelle(), ThemedLabel.Style.SECONDAIRE), BorderLayout.WEST);
        boolean disponible = m.getSprint() <= 1;
        JLabel etat = new JLabel(disponible ? "Disponible" : "Prévu au Sprint " + m.getSprint());
        etat.setFont(etat.getFont().deriveFont(Font.BOLD, 12f));
        etat.setForeground(disponible ? Theme.SUCCES : Theme.AVERTISSEMENT);
        p.add(etat, BorderLayout.EAST);
        return p;
    }
}
