package com.dentacare.ui;

import javax.swing.JLabel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;

/** Petit message de confirmation (« Patient enregistré ») qui s'efface tout seul, en bas à droite de la fenêtre. */
final class Toast {

    private Toast() {
    }

    static void succes(Component depuis, String message) {
        afficher(depuis, "✓  " + message, Theme.succes());
    }

    /** Rappel discret (« Sélectionnez d'abord une ligne ») : remplace les boutons grisés qui semblaient morts. */
    static void indice(Component depuis, String message) {
        afficher(depuis, "ℹ  " + message, Theme.accent());
    }

    static void afficher(Component depuis, String message, Color couleur) {
        Window parent = SwingUtilities.getWindowAncestor(depuis);
        if (parent == null || !parent.isShowing()) {
            return;
        }
        JWindow fenetre = new JWindow(parent);
        fenetre.setBackground(new Color(0, 0, 0, 0));
        JLabel texte = new JLabel(message) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(couleur);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        texte.setOpaque(false);
        texte.setForeground(Color.WHITE);
        texte.setFont(texte.getFont().deriveFont(Font.BOLD, 14f));
        texte.setBorder(new EmptyBorder(12, 20, 12, 20));
        fenetre.setContentPane(texte);
        fenetre.pack();
        fenetre.setLocation(parent.getX() + parent.getWidth() - fenetre.getWidth() - 36,
                parent.getY() + parent.getHeight() - fenetre.getHeight() - 48);
        fenetre.setAlwaysOnTop(true);
        fenetre.setVisible(true);
        Timer t = new Timer(2600, e -> fenetre.dispose());
        t.setRepeats(false);
        t.start();
    }
}
