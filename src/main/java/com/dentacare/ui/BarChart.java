package com.dentacare.ui;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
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

    // --- animation ---
    private static final double DUREE_BARRE_MS = 700;   // croissance d'une barre
    private static final double DECALAGE_MAX_MS = 70;   // décalage entre deux barres consécutives
    private static final double DECALAGE_TOTAL_MS = 350; // plafond du décalage cumulé
    private static final double LISSAGE_SURVOL_MS = 85; // constante de temps du survol (plus grand = plus doux)

    private double[] avancement = new double[0]; // 0..1 par barre (entrée)
    private double[] emphase = new double[0];    // 0..1 par barre (mise en avant, lissée)
    private int survol = -1;
    private int debutZone;
    private int pasZone = 1;
    private int nbZones;
    private final javax.swing.Timer animation = new javax.swing.Timer(16, null);
    private long debutAnimation;
    private long dernierImage;

    BarChart() {
        setPreferredSize(new Dimension(300, 200));
        animation.setCoalesce(true);
        animation.addActionListener(e -> imageSuivante());
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                // Toute la colonne de la barre compte : pas de « trou » (et donc pas de clignotement) entre deux barres.
                int trouve = -1;
                if (nbZones > 0 && e.getX() >= debutZone && e.getX() < debutZone + pasZone * nbZones) {
                    trouve = Math.min(nbZones - 1, (e.getX() - debutZone) / pasZone);
                }
                changerSurvol(trouve);
            }
        });
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                changerSurvol(-1);
            }
        });
    }

    private void changerSurvol(int trouve) {
        if (trouve != survol) {
            survol = trouve;
            setCursor(java.awt.Cursor.getPredefinedCursor(trouve >= 0 ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
            demarrer();
        }
    }

    private void demarrer() {
        if (!animation.isRunning()) {
            dernierImage = System.nanoTime();
            animation.start();
        }
    }

    /** Indice de la barre mise en avant au repos (ou sous le curseur). */
    private int cibleEmphase() {
        int n = valeurs.size();
        if (survol >= 0 && survol < n) {
            return survol;
        }
        if (surlignerMax) {
            int cible = 0;
            int i = 0;
            double best = -1;
            for (double v : valeurs.values()) {
                if (v > best) {
                    best = v;
                    cible = i;
                }
                i++;
            }
            return cible;
        }
        return n - 1;
    }

    /** Fait avancer l'entrée des barres et le fondu de la mise en avant, selon le temps réel écoulé. */
    private void imageSuivante() {
        long maintenant = System.nanoTime();
        double dt = Math.min(64, (maintenant - dernierImage) / 1_000_000.0); // ms, plafonné après une pause
        dernierImage = maintenant;
        boolean enCours = false;

        double ecoule = (System.currentTimeMillis() - debutAnimation);
        int n = avancement.length;
        double decalage = n > 1 ? Math.min(DECALAGE_MAX_MS, DECALAGE_TOTAL_MS / (n - 1)) : 0;
        for (int i = 0; i < n; i++) {
            double t = Math.max(0, Math.min(1, (ecoule - i * decalage) / DUREE_BARRE_MS));
            avancement[i] = 1 - Math.pow(1 - t, 4); // ralentissement très progressif en fin de course
            if (t < 1) {
                enCours = true;
            }
        }

        int cible = cibleEmphase();
        double k = 1 - Math.exp(-dt / LISSAGE_SURVOL_MS); // lissage indépendant de la cadence d'images
        for (int i = 0; i < emphase.length; i++) {
            double objectif = i == cible ? 1 : 0;
            double ecart = objectif - emphase[i];
            if (Math.abs(ecart) < 0.004) {
                emphase[i] = objectif;
            } else {
                emphase[i] += ecart * k;
                enCours = true;
            }
        }
        repaint();
        if (!enCours) {
            animation.stop();
        }
    }

    void setValeurs(Map<String, Double> valeurs, String messageVide) {
        if (this.valeurs.equals(valeurs) && !valeurs.isEmpty()) {
            repaint(); // mêmes chiffres : pas de nouvelle animation
            return;
        }
        this.valeurs = new LinkedHashMap<>(valeurs);
        this.messageVide = messageVide;
        int n = this.valeurs.size();
        avancement = new double[n];
        emphase = new double[n];
        survol = -1;
        int cible = cibleEmphase();
        if (cible >= 0 && cible < n) {
            emphase[cible] = 1; // la barre de départ est déjà « allumée » : seule sa bulle apparaît en fondu
        }
        debutAnimation = System.currentTimeMillis();
        demarrer();
        repaint();
    }

    /** true : met en avant la barre la plus haute ; false (défaut) : la dernière. */
    void setSurlignerMax(boolean surlignerMax) {
        this.surlignerMax = surlignerMax;
    }

    void setFormat(java.util.function.DoubleFunction<String> format) {
        this.format = format;
    }

    private static Color melange(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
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

        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        int n = valeurs.size();
        int pas = Math.max(1, zone / n);
        int largeur = Math.min(46, Math.max(10, pas - 14));
        int x = gauche + (zone - pas * n) / 2;
        debutZone = x;
        pasZone = pas;
        nbZones = n;
        Color repos = Theme.isSombre() ? new Color(0x1C4A43) : new Color(0xB7E6D9);
        Color accent = Theme.accent();
        int i = 0;
        for (Map.Entry<String, Double> e : valeurs.entrySet()) {
            double entree = i < avancement.length ? avancement[i] : 1;
            double lumiere = i < emphase.length ? emphase[i] : 0;
            // hauteur en sous-pixels : pas de saut d'un pixel entier d'une image à l'autre
            double cibleH = Math.max(4, (bas - haut) * (e.getValue() / plafond));
            double hauteur = cibleH * entree;
            double bx = x + (pas - largeur) / 2.0;
            if (hauteur > 0.5) {
                g2.setColor(melange(repos, accent, lumiere));
                double arc = Math.min(largeur, hauteur);
                g2.fill(new RoundRectangle2D.Double(bx, bas - hauteur, largeur, hauteur, arc, arc));
            }
            // bulle : fondu + légère montée, enchaînée en douceur d'une barre à l'autre
            double alpha = lumiere * Math.max(0, Math.min(1, (entree - 0.55) / 0.45));
            if (alpha > 0.01) {
                String v = format.apply(e.getValue());
                int pw = fm.stringWidth(v) + 20;
                int px = (int) Math.max(gauche, Math.min(w - pw - 2, bx + largeur / 2.0 - pw / 2.0));
                double py = Math.max(0, bas - hauteur - 30) + (1 - alpha) * 6;
                int a255 = (int) Math.round(255 * alpha);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), a255));
                g2.fill(new RoundRectangle2D.Double(px, py, pw, 24, 24, 24));
                g2.setColor(new Color(255, 255, 255, a255));
                g2.drawString(v, px + 10, (float) (py + 16));
            }
            g2.setColor(Theme.texteSecondaire());
            String etiquette = e.getKey();
            g2.drawString(etiquette, (int) Math.round(bx + (largeur - fm.stringWidth(etiquette)) / 2.0), h - 7);
            x += pas;
            i++;
        }
        g2.dispose();
    }
}
