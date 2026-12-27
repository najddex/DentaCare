package com.dentacare.ui;

import javax.swing.JComponent;
import javax.swing.JLayer;
import javax.swing.Timer;
import javax.swing.plaf.LayerUI;
import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * Transition douce entre deux écrans : un voile de la couleur du fond s'efface en ~220 ms
 * (courbe « ease-out ») au-dessus du contenu qui vient d'être affiché.
 */
final class Fondu extends LayerUI<JComponent> {

    private static final int DUREE_MS = 220;
    private float voile;
    private Timer timer;

    /** Enveloppe le composant dans un JLayer pilotable par cette transition. */
    static JLayer<JComponent> envelopper(JComponent contenu, Fondu fondu) {
        return new JLayer<>(contenu, fondu);
    }

    void lancer(JComponent source) {
        if (timer != null) {
            timer.stop();
        }
        voile = 1f;
        long debut = System.nanoTime();
        timer = new Timer(12, e -> {
            float t = Math.min(1f, (System.nanoTime() - debut) / (DUREE_MS * 1_000_000f));
            voile = (float) Math.pow(1 - t, 2.2);
            source.repaint();
            if (t >= 1f) {
                voile = 0f;
                ((Timer) e.getSource()).stop();
            }
        });
        timer.start();
        source.repaint();
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        super.paint(g, c);
        if (voile > 0.01f) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, voile)));
            g2.setColor(Theme.fond());
            g2.fillRect(0, 0, c.getWidth(), c.getHeight());
            g2.dispose();
        }
    }

    /** Applique un changement de thème, puis efface en douceur une image de l'ancien écran. */
    static void theme(javax.swing.JFrame fenetre, Runnable changement) {
        javax.swing.JRootPane racine = fenetre.getRootPane();
        java.awt.image.BufferedImage avant = new java.awt.image.BufferedImage(Math.max(1, racine.getWidth()),
                Math.max(1, racine.getHeight()), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D dessin = avant.createGraphics();
        racine.getLayeredPane().paint(dessin);
        dessin.dispose();
        float[] opacite = {1f};
        JComponent voile = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.SrcOver.derive(opacite[0]));
                g2.drawImage(avant, 0, 0, null);
                g2.dispose();
            }
        };
        java.awt.Component ancien = fenetre.getGlassPane();
        fenetre.setGlassPane(voile);
        voile.setVisible(true);
        changement.run();
        long debut = System.nanoTime();
        Timer t = new Timer(15, null);
        t.addActionListener(e -> {
            float p = Math.min(1f, (System.nanoTime() - debut) / 400_000_000f);
            opacite[0] = 1f - p * p * (3 - 2 * p);
            voile.repaint();
            if (p >= 1f) {
                t.stop();
                voile.setVisible(false);
                fenetre.setGlassPane(ancien);
            }
        });
        t.start();
    }
}
