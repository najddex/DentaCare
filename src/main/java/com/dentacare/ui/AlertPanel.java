package com.dentacare.ui;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;

/** Alerte d'erreur de la charte : fond rouge à 12 %, barre gauche rouge de 4 px, texte rouge gras. */
final class AlertPanel extends JPanel {

    private final JLabel texte = new JLabel();
    private final int largeurTexte;

    AlertPanel(int largeurTexte) {
        super(new BorderLayout());
        this.largeurTexte = largeurTexte;
        setOpaque(false);
        setBorder(new EmptyBorder(10, 16, 10, 12));
        add(texte, BorderLayout.CENTER);
        appliquerStyle();
        setVisible(false);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (texte != null) {
            appliquerStyle();
        }
    }

    private void appliquerStyle() {
        Font base = UIManager.getFont("Label.font");
        texte.setFont(base.deriveFont(Font.BOLD, 13f));
        texte.setForeground(Theme.erreur());
    }

    void afficher(String message) {
        String propre = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        texte.setText("<html><body style='width: " + largeurTexte + "px'>" + propre + "</body></html>");
        setVisible(true);
        revalidate();
        repaint();
    }

    void masquer() {
        setVisible(false);
        revalidate();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape forme = new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8);
        g2.setColor(new Color(Theme.erreur().getRed(), Theme.erreur().getGreen(), Theme.erreur().getBlue(), 31));
        g2.fill(forme);
        g2.setClip(forme);
        g2.setColor(Theme.erreur());
        g2.fillRect(0, 0, 4, getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
