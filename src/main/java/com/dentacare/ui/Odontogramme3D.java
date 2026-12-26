package com.dentacare.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

/** Odontogramme 3D en Java2D pur : maillages, rotation à la souris, zoom et sélection d'une dent. */
final class Odontogramme3D extends JComponent {

    private static final int M = 24; // facettes autour d'une dent
    private static final Color EMAIL = new Color(0xEDE7D6);
    private static final Color IVOIRE = new Color(0xD9C49A);

    private record Face(int dent, double[][] pts, double[] centre, boolean racine, boolean dessus, int secteur) { }

    private record Vue(int dent, Path2D forme, double z, Color couleur) { }

    private final List<Face> maillage = new ArrayList<>();
    private final List<Vue> vues = new ArrayList<>();
    private final Map<Integer, double[]> centres = new java.util.LinkedHashMap<>();
    private Map<Integer, Integer> etats = Map.of();
    private int choisie;
    private double lacet;
    private double tangage;
    private boolean voirRacines;
    private double zoom = 1;
    private double[] cible = {0, 0, 0};
    private Point depart;
    private Point dernier;

    Odontogramme3D(IntConsumer clic) {
        construire();
        setPreferredSize(new Dimension(460, 520));
        setLayout(new BorderLayout());
        JPanel outils = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 6));
        outils.setOpaque(false);
        bouton(outils, "Zoom +", () -> zoomer(1.25));
        bouton(outils, "Zoom -", () -> zoomer(0.8));
        bouton(outils, "Voir la dent", () -> {
            if (centres.containsKey(choisie)) {
                cible = centres.get(choisie);
                zoom = 3.5;
            }
        });
        bouton(outils, "Réinitialiser", () -> {
            cible = new double[]{0, 0, 0};
            zoom = 1;
            lacet = 0;
            tangage = 0;
        });
        bouton(outils, "Racines", () -> voirRacines = !voirRacines);
        add(outils, BorderLayout.SOUTH);
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                depart = e.getPoint();
                dernier = depart;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                lacet += (e.getX() - dernier.x) * 0.01;
                tangage = Math.max(-1.55, Math.min(1.55, tangage + (e.getY() - dernier.y) * 0.01));
                dernier = e.getPoint();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (depart != null && depart.distance(e.getPoint()) < 5) {
                    for (int i = vues.size() - 1; i >= 0; i--) {
                        if (vues.get(i).dent() != 0 && vues.get(i).forme().contains(e.getPoint())) {
                            clic.accept(vues.get(i).dent());
                            return;
                        }
                    }
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                zoomer(Math.pow(0.88, e.getPreciseWheelRotation()));
            }
        };
        addMouseListener(souris);
        addMouseMotionListener(souris);
        addMouseWheelListener(souris);
    }

    private void bouton(JPanel p, String texte, Runnable action) {
        JButton b = new OdontoVue.Bouton(texte, false);
        b.setPreferredSize(new Dimension(122, 32));
        b.addActionListener(e -> {
            action.run();
            repaint();
        });
        p.add(b);
    }

    private void zoomer(double f) {
        zoom = Math.max(0.5, Math.min(7, zoom * f));
        repaint();
    }

    void montrer(Map<Integer, Integer> nouveaux, int selection) {
        etats = nouveaux;
        choisie = selection;
        repaint();
    }

    static int racines(int numero) {
        int rang = numero % 10;
        boolean haut = numero < 30;
        return rang >= 6 ? (haut ? 3 : 2) : rang == 4 && haut ? 2 : 1;
    }

    // ------------------------------------------------------------------ maillage

    private void construire() {
        gencive(1);
        gencive(-1);
        for (int quadrant = 1; quadrant <= 4; quadrant++) {
            double sens = quadrant <= 2 ? 1 : -1;
            double cote = quadrant == 1 || quadrant == 4 ? -1 : 1;
            double angle = 0;
            double parcouru = 0;
            double cumul = 0;
            for (int rang = 1; rang <= 8; rang++) {
                double large = rang >= 6 ? 11 : rang >= 4 ? 8 : rang == 3 ? 7.5 : 7;
                while (parcouru < cumul + large / 2) {
                    angle += 0.002;
                    parcouru += 0.002 * Math.hypot(40 * Math.cos(angle), 55 * Math.sin(angle));
                }
                cumul += large;
                double nx = cote * Math.sin(angle) / 40;
                double nz = Math.cos(angle) / 55;
                double n = Math.hypot(nx, nz);
                dent(quadrant * 10 + rang, new double[]{cote * 40 * Math.sin(angle), 55 * Math.cos(angle) - 27,
                        nx / n, nz / n, sens}, large * 0.98);
            }
        }
    }

    private void gencive(int sens) {
        double[][][] a = new double[61][M][];
        double[][] milieux = new double[61][];
        for (int k = 0; k <= 60; k++) {
            double s = (k - 30) / 30.0 * 1.56;
            double cote = Math.signum(s);
            double nx = cote * Math.sin(Math.abs(s)) / 40;
            double nz = Math.cos(s) / 55;
            double n = Math.hypot(nx, nz);
            double[] r = {40 * Math.sin(s), 55 * Math.cos(s) - 27, nx / n, nz / n, sens};
            double bout = k == 0 || k == 60 ? 0.3 : 1;
            for (int i = 0; i < M; i++) {
                double t = i * 2 * Math.PI / M;
                a[k][i] = monde(r, 0, -3 + 4 * bout * Math.sin(t), 7.2 * bout * Math.cos(t));
            }
            milieux[k] = monde(r, 0, -3, 0);
        }
        for (int k = 0; k < 60; k++) {
            coudre(0, new double[][][]{a[k], a[k + 1]}, milieux[k], false);
        }
    }

    /** Repère local (tangente, hauteur depuis le collet, vers l'extérieur) vers le repère de la bouche. */
    private static double[] monde(double[] r, double x, double y, double z) {
        return new double[]{r[0] + z * r[2] + x * r[3], r[4] * (33 + r[1] + z * r[3] - x * r[2]), y};
    }

    private void dent(int numero, double[] repere, double l) {
        int rang = numero % 10;
        double p = rang >= 6 ? l * 1.05 : rang >= 4 ? l * 1.15 : l * 0.9;
        centres.put(numero, monde(repere, 0, 4, 0));
        double[] milieu = monde(repere, 0, 3, 0);
        // couronne : hauteur, largeur, épaisseur de chaque anneau
        double[][] profil = {{-1, .80, .80}, {1, .94, .95}, {3, 1.03, 1.04}, {4.6, 1, 1}, {5.8, .93, .90},
                {6.7, .80, .76}, {7.1, .58, .52}, {6.8, .30, .26}, {6.2, .02, .02}};
        double[][][] anneaux = new double[profil.length][M][];
        for (int k = 0; k < profil.length; k++) {
            for (int i = 0; i < M; i++) {
                double t = i * 2 * Math.PI / M;
                double y = profil[k][0];
                double ep = profil[k][2];
                if (rang >= 4 && k >= 5) { // cuspides et fosse centrale
                    double bosse = rang >= 6 ? Math.abs(Math.sin(2 * t)) : Math.abs(Math.sin(t));
                    y += k == 8 ? 0 : (bosse - 0.4) * (k == 7 ? 1.0 : 2.0);
                } else if (rang == 3 && k >= 4) { // pointe de la canine
                    y += (k - 3) * 0.55;
                } else if (rang < 3 && k >= 3) { // bord tranchant de l'incisive
                    ep *= Math.max(0.15, 1 - (k - 2) * 0.17);
                    y = k == 8 ? 7.4 : y + 0.3;
                }
                anneaux[k][i] = monde(repere, carre(Math.cos(t), rang) * l / 2 * profil[k][1], y,
                        carre(Math.sin(t), rang) * p / 2 * ep);
            }
        }
        coudre(numero, lisser(anneaux), milieu, false);
        int nb = racines(numero);
        for (int n = 0; n < nb; n++) {
            double dx = nb == 1 ? 0 : nb == 2 && rang >= 6 ? (n - 0.5) * l * 0.45 : n == 2 ? 0 : (n - 0.5) * l * 0.45;
            double dz = nb == 3 ? (n == 2 ? -p * 0.24 : p * 0.14) : nb == 2 && rang < 6 ? (n - 0.5) * p * 0.3 : 0;
            double long_ = rang == 3 ? 10 : 8;
            double rayon = nb == 1 ? l * 0.31 : l * 0.19;
            double[][][] tube = new double[7][M][];
            for (int k = 0; k < 7; k++) {
                double f = k / 6.0;
                double r = rayon * (1 - 0.65 * f * f);
                for (int i = 0; i < M; i++) {
                    double t = i * 2 * Math.PI / M;
                    tube[k][i] = monde(repere, dx * (1 + f * 0.7) + r * Math.cos(t), 0.3 - long_ * f,
                            dz * (1 + f * 0.7) + r * Math.sin(t));
                }
            }
            coudre(numero, tube, monde(repere, dx * 1.3, -long_ / 2, dz * 1.3), true);
        }
    }

    private static double carre(double v, int rang) {
        return Math.signum(v) * Math.pow(Math.abs(v), rang >= 6 ? 0.6 : rang >= 4 ? 0.75 : 0.85);
    }

    /** Ajoute un anneau intermédiaire (Catmull-Rom) entre deux anneaux, pour une surface lisse. */
    private static double[][][] lisser(double[][][] a) {
        double[][][] r = new double[a.length * 2 - 1][M][3];
        for (int k = 0; k < a.length; k++) {
            for (int i = 0; i < M; i++) {
                r[2 * k][i] = a[k][i];
                if (k + 1 < a.length) {
                    for (int c = 0; c < 3; c++) {
                        r[2 * k + 1][i][c] = (9 * (a[k][i][c] + a[k + 1][i][c])
                                - a[Math.max(0, k - 1)][i][c] - a[Math.min(a.length - 1, k + 2)][i][c]) / 16;
                    }
                }
            }
        }
        return r;
    }

    private void coudre(int dent, double[][][] a, double[] centre, boolean racine) {
        for (int k = 0; k + 1 < a.length; k++) {
            for (int i = 0; i < M; i++) {
                int j = (i + 1) % M;
                maillage.add(new Face(dent, new double[][]{a[k][i], a[k][j], a[k + 1][j], a[k + 1][i]},
                        centre, racine, !racine && k >= 10, i));
            }
        }
    }

    // ------------------------------------------------------------------ rendu

    private double[] tourner(double x, double y, double z) {
        double x1 = x * Math.cos(lacet) + z * Math.sin(lacet);
        double z1 = z * Math.cos(lacet) - x * Math.sin(lacet);
        return new double[]{x1, y * Math.cos(tangage) - z1 * Math.sin(tangage),
                z1 * Math.cos(tangage) + y * Math.sin(tangage)};
    }

    private Point2D projeter(double[] v, double echelle, double[] c) {
        double f = 320 / (320 - (v[2] - c[2]));
        return new Point2D.Double(getWidth() / 2.0 + (v[0] - c[0]) * f * echelle,
                getHeight() / 2.0 - 16 - (v[1] - c[1]) * f * echelle);
    }

    private Color matiere(Face f, int etat) {
        boolean patch = f.dessus() && f.secteur() < M / 3;
        Color c = f.racine() ? IVOIRE : EMAIL;
        if (etat == 1 && patch) {
            c = new Color(0x4A2618);
        } else if (etat == 2 && !f.racine()) {
            c = new Color(0xF0C063);
        } else if (etat == 3 && f.dessus() && f.secteur() < M / 2) {
            c = new Color(0x7F8B96);
        } else if (etat == 4 && !f.racine()) {
            c = new Color(0xD8AE4A);
        } else if (etat == 6 && (f.racine() || patch)) {
            c = new Color(0xB4558F);
        }
        return c;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = OdontoVue.lisse(g);
        int w = getWidth();
        int h = getHeight();
        g2.setPaint(new RadialGradientPaint(w / 2f, h / 2f, Math.max(w, h) * 0.65f, new float[]{0f, 1f},
                new Color[]{new Color(0x22344A), OdontoVue.NUIT}));
        g2.fillRoundRect(0, 0, w, h, 16, 16);
        double echelle = Math.min(w / 110.0, (h - 50) / 145.0) * zoom;
        double[] c = tourner(cible[0], cible[1], cible[2]);
        vues.clear();
        boolean deFace = Math.cos(lacet) * Math.cos(tangage) > 0;
        for (Face f : maillage) {
            if (f.racine() && !voirRacines) {
                continue;
            }
            double[][] v = new double[4][];
            double[] m = new double[3];
            for (int i = 0; i < 4; i++) {
                v[i] = tourner(f.pts()[i][0], f.pts()[i][1], f.pts()[i][2]);
                for (int k = 0; k < 3; k++) {
                    m[k] += v[i][k] / 4;
                }
            }
            // normale par les diagonales, orientée vers l'extérieur de la pièce
            double ax = v[2][0] - v[0][0], ay = v[2][1] - v[0][1], az = v[2][2] - v[0][2];
            double bx = v[3][0] - v[1][0], by = v[3][1] - v[1][1], bz = v[3][2] - v[1][2];
            double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            double[] o = tourner(f.centre()[0], f.centre()[1], f.centre()[2]);
            double n = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (nx * (m[0] - o[0]) + ny * (m[1] - o[1]) + nz * (m[2] - o[2]) < 0) {
                n = -n;
            }
            if (n == 0 || nz / n < -0.15) {
                continue;
            }
            nx /= n;
            ny /= n;
            nz /= n;
            double diffus = Math.max(0, -0.45 * nx + 0.55 * ny + 0.70 * nz);
            double reflet = Math.pow(Math.max(0, -0.24 * nx + 0.30 * ny + 0.92 * nz), 28);
            double bord = Math.pow(1 - Math.max(0, nz), 2);
            int etat = etats.getOrDefault(f.dent(), 0);
            Color base = f.dent() == 0 ? new Color(0xC96F7E) : matiere(f, etat);
            if (f.dent() % 10 >= 4 && f.dessus() && f.secteur() % (M / 4) == 0) {
                base = base.darker(); // sillons des molaires et prémolaires
            }
            double ombre = 0.30 + 0.68 * diffus;
            boolean elue = f.dent() != 0 && f.dent() == choisie;
            int r = borne(base.getRed() * ombre * (elue ? 0.45 : 1) + reflet * 120 + bord * 40);
            int vert = borne(base.getGreen() * ombre + reflet * 120 + bord * (elue ? 160 : 70));
            int bleu = borne(base.getBlue() * ombre + reflet * 120 + bord * (elue ? 180 : 110) + (elue ? 60 : 0));
            Path2D forme = new Path2D.Double();
            for (int i = 0; i < 4; i++) {
                Point2D q = projeter(v[i], echelle, c);
                if (i == 0) {
                    forme.moveTo(q.getX(), q.getY());
                } else {
                    forme.lineTo(q.getX(), q.getY());
                }
            }
            forme.closePath();
            vues.add(new Vue(f.dent(), forme, m[2] - (f.dent() == 0 ? (deFace ? 5 : -5) : 0), new Color(r, vert, bleu, etat == 5 ? 30 : 255)));
        }
        vues.sort(Comparator.comparingDouble(Vue::z));
        for (Vue v : vues) {
            g2.setColor(v.couleur());
            g2.fill(v.forme());
            if (v.couleur().getAlpha() == 255) { // bouche les fentes entre facettes voisines
                g2.setStroke(new BasicStroke(0.7f));
                g2.draw(v.forme());
            }
        }
        centres.forEach((numero, centre) -> {
            double loin = Math.hypot(centre[0], Math.abs(centre[1]) - 6);
            Point2D q = projeter(tourner(centre[0] * (1 + 11 / loin), centre[1]
                    + Math.signum(centre[1]) * (Math.abs(centre[1]) - 6) * 11 / loin, centre[2]), echelle, c);
            g2.setColor(numero == choisie ? OdontoVue.CYAN : new Color(255, 255, 255, 150));
            g2.drawString(String.valueOf(numero), (float) q.getX() - 7, (float) q.getY() + 4);
        });
        g2.setColor(new Color(0x8FA0B5));
        g2.drawString("Glisser : tourner   Molette : zoom   Clic : choisir une dent", 14, 20);
        g2.dispose();
    }

    private static int borne(double v) {
        return (int) Math.max(0, Math.min(255, v));
    }
}
