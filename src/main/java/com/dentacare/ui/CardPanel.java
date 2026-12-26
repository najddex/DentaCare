package com.dentacare.ui;

import javax.swing.JPanel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** Carte de la charte : surface blanche (ou sombre), bordure 1 px, coins arrondis. */
class CardPanel extends JPanel {

    private final int arc;

    CardPanel(LayoutManager layout, int arc) {
        super(layout);
        this.arc = arc;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int rayon = Math.max(arc, 24);
        int w = getWidth() - 1;
        int h = getHeight() - 3;
        if (!Theme.isSombre()) {
            g2.setColor(new java.awt.Color(17, 24, 39, 8)); // ombre très douce
            g2.fillRoundRect(0, 2, w, h, rayon, rayon);
        }
        g2.setColor(Theme.surface());
        g2.fillRoundRect(0, 0, w, h, rayon, rayon);
        if (Theme.isSombre()) {
            g2.setColor(Theme.bordure());
            g2.drawRoundRect(0, 0, w, h, rayon, rayon);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
