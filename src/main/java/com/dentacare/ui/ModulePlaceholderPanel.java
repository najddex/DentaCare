package com.dentacare.ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;

/**
 * Écran provisoire d'un module pas encore développé : rappelle le sprint prévu et les
 * fonctionnalités du cahier des charges. À remplacer par le vrai écran du module
 * (voir {@code MainFrame.enregistrerModules()}).
 */
final class ModulePlaceholderPanel extends FondPanel {

    ModulePlaceholderPanel(AppModule module) {
        super(new BorderLayout(0, 24));

        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        ThemedLabel titre = new ThemedLabel(module.getLibelle(), ThemedLabel.Style.TITRE);
        ThemedLabel sousTitre = new ThemedLabel("Ce module sera développé au Sprint " + module.getSprint() + ".",
                ThemedLabel.Style.SOUS_TITRE);
        titre.setAlignmentX(LEFT_ALIGNMENT);
        sousTitre.setAlignmentX(LEFT_ALIGNMENT);
        entete.add(titre);
        entete.add(Box.createVerticalStrut(4));
        entete.add(sousTitre);
        add(entete, BorderLayout.NORTH);

        CardPanel carte = new CardPanel(new BorderLayout(0, 12), 14);
        carte.setBorder(new EmptyBorder(20, 24, 20, 24));
        carte.add(new ThemedLabel("Fonctionnalités prévues", ThemedLabel.Style.SECTION), BorderLayout.NORTH);

        JPanel liste = new JPanel();
        liste.setOpaque(false);
        liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
        for (String f : module.getFonctionnalites()) {
            ThemedLabel l = new ThemedLabel(f, ThemedLabel.Style.SECONDAIRE);
            l.setAlignmentX(LEFT_ALIGNMENT);
            liste.add(l);
            liste.add(Box.createVerticalStrut(6));
        }
        carte.add(liste, BorderLayout.CENTER);

        JPanel centre = new JPanel(new BorderLayout());
        centre.setOpaque(false);
        centre.add(carte, BorderLayout.NORTH);
        add(centre, BorderLayout.CENTER);
    }
}
