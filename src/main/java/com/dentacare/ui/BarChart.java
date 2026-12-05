package com.dentacare.ui;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/** Histogramme minimal (barres verticales) aux couleurs de la charte, sans bibliothèque externe. */
final class BarChart extends JComponent {

    private Map<String, Double> valeurs = new LinkedHashMap<>();
    private String messageVide = "Aucune donnée sur la période";

    BarChart() {
        setPreferredSize(new Dimension(300, 200));
    }

    void setValeurs(Map<String, Double> valeurs, String messageVide) {
        this.valeurs = new LinkedHashMap<>(valeurs);
        this.messageVide = messageVide;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        FontMetrics fm = g2.getFontMetrics();
        int w = getWidth();
        int h = getHeight();
        g2.setColor(Theme.texteSecondaire());
        if (valeurs.isEmpty() || valeurs.values().stream().allMatch(v -> v == 0)) {
            g2.drawString(messageVide, (w - fm.stringWidth(messageVide)) / 2, h / 2);
            g2.dispose();
            return;
        }
        double max = valeurs.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);
        int bas = h - 26;
        int haut = 22;
        int n = valeurs.size();
        int pas = Math.max(1, (w - 20) / n);
        int largeur = Math.min(56, pas - 12);
        int x = 10 + (w - 20 - pas * n) / 2;
        g2.setColor(Theme.bordure());
        g2.drawLine(8, bas, w - 8, bas);
        for (Map.Entry<String, Double> e : valeurs.entrySet()) {
            int hauteur = (int) Math.round((bas - haut) * (e.getValue() / max));
            int bx = x + (pas - largeur) / 2;
            g2.setColor(Theme.TURQUOISE);
            g2.fillRoundRect(bx, bas - hauteur, largeur, Math.max(hauteur, 2), 6, 6);
            g2.setColor(Theme.texte());
            String valeur = e.getValue() == Math.floor(e.getValue())
                    ? String.valueOf(e.getValue().longValue()) : String.format("%.0f", e.getValue());
            g2.drawString(valeur, bx + (largeur - fm.stringWidth(valeur)) / 2, bas - hauteur - 4);
            g2.setColor(Theme.texteSecondaire());
            String etiquette = e.getKey();
            g2.drawString(etiquette, bx + (largeur - fm.stringWidth(etiquette)) / 2, h - 8);
            x += pas;
        }
        g2.dispose();
    }
}
