package com.dentacare.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Icônes vectorielles « trait fin » dessinées en Java2D, à la couleur du texte du composant. */
final class Icones implements Icon {

    enum Type { ACCUEIL, PATIENTS, AGENDA, FINANCE, STATS, UTILISATEURS, RECHERCHE, PLUS, CALENDRIER, EURO, ALERTE, CHEVRON_G, CHEVRON_D }

    private final Type type;
    private final int taille;

    Icones(Type type, int taille) {
        this.type = type;
        this.taille = taille;
    }

    @Override
    public int getIconWidth() {
        return taille;
    }

    @Override
    public int getIconHeight() {
        return taille;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        double k = taille / 24.0;
        g2.scale(k, k);
        g2.setColor(c.getForeground());
        g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (type) {
            case ACCUEIL -> {
                Path2D p = new Path2D.Double();
                p.moveTo(3.5, 11);
                p.lineTo(12, 4);
                p.lineTo(20.5, 11);
                p.moveTo(6, 9.5);
                p.lineTo(6, 20);
                p.lineTo(18, 20);
                p.lineTo(18, 9.5);
                g2.draw(p);
                g2.draw(new Line2D.Double(10, 20, 10, 14));
                g2.draw(new Line2D.Double(14, 20, 14, 14));
                g2.draw(new Line2D.Double(10, 14, 14, 14));
            }
            case PATIENTS -> {
                g2.draw(new Ellipse2D.Double(8, 4, 8, 8));
                g2.draw(new Arc2D.Double(4, 14, 16, 12, 0, 180, Arc2D.OPEN));
            }
            case AGENDA, CALENDRIER -> {
                g2.draw(new RoundRectangle2D.Double(3.5, 5, 17, 15.5, 4, 4));
                g2.draw(new Line2D.Double(3.5, 10, 20.5, 10));
                g2.draw(new Line2D.Double(8, 3, 8, 6.5));
                g2.draw(new Line2D.Double(16, 3, 16, 6.5));
            }
            case FINANCE, EURO -> {
                g2.draw(new RoundRectangle2D.Double(3, 6, 18, 13, 4, 4));
                g2.draw(new Line2D.Double(3, 10.5, 21, 10.5));
                g2.draw(new Line2D.Double(7, 15, 10, 15));
            }
            case STATS -> {
                g2.draw(new Line2D.Double(6, 20, 6, 13));
                g2.draw(new Line2D.Double(12, 20, 12, 5));
                g2.draw(new Line2D.Double(18, 20, 18, 10));
            }
            case UTILISATEURS -> {
                g2.draw(new Ellipse2D.Double(5, 5, 7, 7));
                g2.draw(new Arc2D.Double(2.5, 14, 12, 10, 0, 180, Arc2D.OPEN));
                g2.draw(new Ellipse2D.Double(14, 7, 5.5, 5.5));
                g2.draw(new Arc2D.Double(14.5, 14.5, 8, 8, 0, 180, Arc2D.OPEN));
            }
            case RECHERCHE -> {
                g2.draw(new Ellipse2D.Double(4, 4, 11, 11));
                g2.draw(new Line2D.Double(13, 13, 20, 20));
            }
            case PLUS -> {
                g2.draw(new Line2D.Double(12, 5, 12, 19));
                g2.draw(new Line2D.Double(5, 12, 19, 12));
            }
            case CHEVRON_G -> {
                Path2D p = new Path2D.Double();
                p.moveTo(14.5, 6);
                p.lineTo(8.5, 12);
                p.lineTo(14.5, 18);
                g2.draw(p);
            }
            case CHEVRON_D -> {
                Path2D p = new Path2D.Double();
                p.moveTo(9.5, 6);
                p.lineTo(15.5, 12);
                p.lineTo(9.5, 18);
                g2.draw(p);
            }
            case ALERTE -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 4);
                p.lineTo(21, 20);
                p.lineTo(3, 20);
                p.closePath();
                g2.draw(p);
                g2.draw(new Line2D.Double(12, 10, 12, 14.5));
                g2.draw(new Line2D.Double(12, 17.2, 12, 17.3));
            }
        }
        g2.dispose();
    }
}
