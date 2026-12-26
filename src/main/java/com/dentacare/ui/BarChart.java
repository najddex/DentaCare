package com.dentacare.ui;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Histogramme moderne : barres arrondies bleu clair, grille en pointillés, barre mise en avant
 * (la dernière, ou la plus haute) en bleu plein avec une bulle de valeur au-dessus.
 */
final class BarChart extends JComponent {

    private Map<String, Double> valeurs = new LinkedHashMap<>();
    private String messageVide = "Aucune donnée sur la période";
    private boolean surlignerMax;
    private java.util.function.DoubleFunction<String> format = v -> String.valueOf(Math.round(v));

    private double progression = 1;
    private int survol = -1;
    private int[] debuts = new int[0];
    private int largeurBarre;
    private final javax.swing.Timer animation = new javax.swing.Timer(15, null);
    private long debutAnimation;

    BarChart() {
        setPreferredSize(new Dimension(300, 200));
        animation.addActionListener(e -> {
            double t = Math.min(1, (System.currentTimeMillis() - debutAnimation) / 550.0);
            progression = 1 - Math.pow(1 - t, 3); // ralentissement progressif
            repaint();
            if (t >= 1) {
                animation.stop();
            }
        });
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                int trouve = -1;
                for (int i = 0; i < debuts.length; i++) {
                    if (e.getX() >= debuts[i] - 4 && e.getX() <= debuts[i] + largeurBarre + 4) {
                        trouve = i;
                    }
                }
                if (trouve != survol) {
                    survol = trouve;
                    setCursor(java.awt.Cursor.getPredefinedCursor(trouve >= 0 ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }
        });
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                survol = -1;
                repaint();
            }
        });
    }

    void setValeurs(Map<String, Double> valeurs, String messageVide) {
        boolean identiques = this.valeurs.equals(valeurs);
        this.valeurs = new LinkedHashMap<>(valeurs);
        this.messageVide = messageVide;
        if (identiques) {
            repaint(); // mêmes chiffres : pas de nouvelle animation (la barre ne « remonte » pas pour rien)
            return;
        }
        progression = 0;
        debutAnimation = System.currentTimeMillis();
        animation.restart();
        repaint();
    }

    /** true : met en avant la barre la plus haute ; false (défaut) : la dernière. */
    void setSurlignerMax(boolean surlignerMax) {
        this.surlignerMax = surlignerMax;
    }

    void setFormat(java.util.function.DoubleFunction<String> format) {
        this.format = format;
    }

    private static String court(double v) {
        if (v >= 1_000_000) {
            return String.format("%.1fM", v / 1_000_000);
        }
        return v >= 1000 ? Math.round(v / 1000.0) + "K" : String.valueOf(Math.round(v));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont().deriveFont(12f));
        FontMetrics fm = g2.getFontMetrics();
        int w = getWidth();
        int h = getHeight();
        if (valeurs.isEmpty() || valeurs.values().stream().allMatch(v -> v == 0)) {
            g2.setColor(Theme.texteSecondaire());
            g2.drawString(messageVide, (w - fm.stringWidth(messageVide)) / 2, h / 2);
            g2.dispose();
            return;
        }
        double max = valeurs.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);
        double plafond = max * 1.15;
        int gauche = fm.stringWidth(court(plafond)) + 14;
        int haut = 30;
        int bas = h - 26;
        int zone = w - gauche - 6;

        // grille
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{3f, 4f}, 0f));
        for (int i = 0; i <= 3; i++) {
            int y = bas - (bas - haut) * i / 3;
            g2.setColor(Theme.bordure());
            g2.drawLine(gauche, y, w - 4, y);
            g2.setColor(Theme.texteSecondaire());
            String e = court(plafond * i / 3);
            g2.drawString(e, gauche - 8 - fm.stringWidth(e), y + 4);
        }
        g2.setStroke(new BasicStroke(1f));

        int n = valeurs.size();
        int pas = Math.max(1, zone / n);
        int largeur = Math.min(46, Math.max(10, pas - 14));
        int x = gauche + (zone - pas * n) / 2;
        int cible = 0;
        if (surlignerMax) {
            int i = 0;
            double best = -1;
            for (double v : valeurs.values()) {
                if (v > best) {
                    best = v;
                    cible = i;
                }
                i++;
            }
        } else {
            cible = n - 1;
        }
        if (survol >= 0 && survol < n) {
            cible = survol; // la barre survolée prend la vedette
        }
        debuts = new int[n];
        largeurBarre = largeur;
        int i = 0;
        for (Map.Entry<String, Double> e : valeurs.entrySet()) {
            int hauteur = (int) Math.round((bas - haut) * (e.getValue() / plafond) * progression);
            if (e.getValue() > 0) {
                hauteur = Math.max(hauteur, 4);
            }
            int bx = x + (pas - largeur) / 2;
            debuts[i] = bx;
            boolean actif = i == cible;
            g2.setColor(actif ? Theme.accent() : (Theme.isSombre() ? new Color(0x1C4A43) : new Color(0xB7E6D9)));
            g2.fillRoundRect(bx, bas - hauteur, largeur, hauteur, largeur, largeur);
            if (actif && progression > 0.6) {
                String v = format.apply(e.getValue());
                int pw = fm.stringWidth(v) + 20;
                int px = Math.max(gauche, Math.min(w - pw - 2, bx + largeur / 2 - pw / 2));
                int py = Math.max(0, bas - hauteur - 30);
                g2.setColor(Theme.accent());
                g2.fillRoundRect(px, py, pw, 24, 24, 24);
                g2.setColor(Color.WHITE);
                g2.drawString(v, px + 10, py + 16);
            }
            if (!actif && progression >= 1 && pas >= 44 && e.getValue() > 0) {
                // valeur réelle affichée au-dessus de chaque barre, pas seulement au survol
                String v = format.apply(e.getValue());
                g2.setColor(Theme.texteSecondaire());
                g2.drawString(v, bx + (largeur - fm.stringWidth(v)) / 2, bas - hauteur - 6);
            }
            g2.setColor(Theme.texteSecondaire());
            String etiquette = e.getKey();
            g2.drawString(etiquette, bx + (largeur - fm.stringWidth(etiquette)) / 2, h - 7);
            x += pas;
            i++;
        }
        g2.dispose();
    }
}
