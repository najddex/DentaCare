package com.dentacare.ui;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;

/** Anneau de progression (0 à 100 %) avec la valeur au centre. */
final class RingGauge extends JComponent {

    private double pourcentage;
    private String legende = "";

    private double affiche;
    private double depart;
    private long debut;
    private final javax.swing.Timer animation = new javax.swing.Timer(15, null);

    RingGauge() {
        setPreferredSize(new Dimension(120, 120));
        animation.addActionListener(e -> {
            double t = Math.min(1, (System.currentTimeMillis() - debut) / 700.0);
            affiche = depart + (pourcentage - depart) * (1 - Math.pow(1 - t, 3));
            repaint();
            if (t >= 1) {
                animation.stop();
            }
        });
    }

    void set(double pourcentage, String legende) {
        this.pourcentage = Math.max(0, Math.min(100, pourcentage));
        this.legende = legende;
        depart = affiche;
        debut = System.currentTimeMillis();
        animation.restart();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int d = Math.min(getWidth(), getHeight()) - 16;
        int x = (getWidth() - d) / 2;
        int y = (getHeight() - d) / 2;
        g2.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Theme.accentDoux());
        g2.draw(new Arc2D.Double(x, y, d, d, 0, 360, Arc2D.OPEN));
        g2.setColor(Theme.accent());
        g2.draw(new Arc2D.Double(x, y, d, d, 90, -360 * affiche / 100.0, Arc2D.OPEN));
        String v = Math.round(affiche) + "%";
        g2.setColor(Theme.texte());
        g2.setFont(getFont().deriveFont(java.awt.Font.BOLD, 22f));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(v, (getWidth() - fm.stringWidth(v)) / 2, getHeight() / 2 + 2);
        g2.setColor(Theme.texteSecondaire());
        g2.setFont(getFont().deriveFont(11f));
        fm = g2.getFontMetrics();
        g2.drawString(legende, (getWidth() - fm.stringWidth(legende)) / 2, getHeight() / 2 + 18);
        g2.dispose();
    }
}
