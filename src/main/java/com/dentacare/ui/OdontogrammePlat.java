package com.dentacare.ui;

import javax.swing.JComponent;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;

/** Odontogramme à plat : deux rangées de 16 dents (numérotation FDI), colorées selon leur état. */
final class OdontogrammePlat extends JComponent {

    private static final int[][] RANGEES = {
            {18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28},
            {48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38}};

    private final Color[] teintes;
    private final Map<Rectangle, Integer> zones = new HashMap<>();
    private Map<Integer, Integer> etats = Map.of();
    private int choisie;

    OdontogrammePlat(Color[] teintes, IntConsumer clic) {
        this.teintes = teintes;
        setPreferredSize(new Dimension(640, 200));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                zones.forEach((zone, dent) -> {
                    if (zone.contains(e.getPoint())) {
                        clic.accept(dent);
                    }
                });
            }
        });
    }

    void montrer(Map<Integer, Integer> nouveaux, int dent) {
        etats = nouveaux;
        choisie = dent;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        zones.clear();
        int pas = Math.max(1, (getWidth() - 16) / 16);
        int largeur = Math.min(46, pas - 6);
        int gauche = (getWidth() - pas * 16) / 2;
        for (int r = 0; r < 2; r++) {
            int y = getHeight() / 2 + (r == 0 ? -92 : 16);
            for (int i = 0; i < 16; i++) {
                int dent = RANGEES[r][i];
                int etat = etats.getOrDefault(dent, 0);
                Rectangle z = new Rectangle(gauche + i * pas + (pas - largeur) / 2, y + (r == 0 ? 20 : 0), largeur, 56);
                zones.put(z, dent);
                g2.setColor(etat == 0 ? Theme.accentDoux() : teintes[etat]);
                g2.fillRoundRect(z.x, z.y, z.width, z.height, 18, 18);
                if (dent == choisie) {
                    g2.setColor(Theme.accent());
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawRoundRect(z.x - 2, z.y - 2, z.width + 4, z.height + 4, 20, 20);
                }
                g2.setColor(Theme.texte());
                String n = String.valueOf(dent);
                g2.drawString(n, z.x + (z.width - g2.getFontMetrics().stringWidth(n)) / 2,
                        r == 0 ? z.y - 7 : z.y + z.height + 16);
            }
        }
        g2.dispose();
    }
}
