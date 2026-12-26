package com.dentacare.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;

/** Dessins de l'odontogramme : arcades lumineuses, coupe anatomique, interrupteurs et boutons. */
final class OdontoVue {
    static final Color NUIT = new Color(0x0E151D);
    static final Color PANNEAU = new Color(0x141C26);
    static final Color BORD = new Color(0x33404F);
    static final Color CYAN = new Color(0x22F0F5);
    private static final Color GLACE = new Color(0x58BDF5);
    private static final Color ROUGE = new Color(0xE8475C);
    private static final Color[] TEINTES = {GLACE, GLACE, new Color(0xF5B942), new Color(0x46D69A),
            new Color(0xA98BF0), new Color(0x4A5563), new Color(0xE66BB5)};

    static Graphics2D lisse(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    private static Color voile(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static void trait(Graphics2D g2, Shape s, Color c, float l) {
        g2.setColor(c);
        g2.setStroke(new BasicStroke(l, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(s);
    }

    /** Halo néon : traits de plus en plus fins qui s'additionnent. */
    private static void lueur(Graphics2D g2, Shape s, Color c, float largeur) {
        for (float l = largeur; l > 1; l -= 2) {
            trait(g2, s, voile(c, 14), l);
        }
    }

    /** Rendu 3D : relief (dôme, cuspides, sillons, cavité) puis éclairage pixel par pixel. */
    private static void volume(Graphics2D g2, Shape forme, Color base, double lx, double ly,
                               double[][] cuspides, Shape sillons, Point2D cavite, double rayonCavite) {
        Rectangle2D b = forme.getBounds2D();
        double q = 2; // suréchantillonnage, net aussi sur les écrans haute densité
        int l = (int) Math.ceil(b.getWidth() * q) + 4;
        int h = (int) Math.ceil(b.getHeight() * q) + 4;
        BufferedImage masque = new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
        BufferedImage creux = new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
        for (BufferedImage image : new BufferedImage[]{masque, creux}) {
            Graphics2D m = lisse(image.getGraphics());
            m.translate(2 - b.getX() * q, 2 - b.getY() * q);
            m.scale(q, q);
            if (image == masque) {
                m.setColor(Color.WHITE);
                m.fill(forme);
            } else {
                for (int k = 3; k >= 1; k--) {
                    trait(m, sillons, voile(Color.WHITE, 85), (float) (b.getWidth() * 0.045 * k));
                }
            }
            m.dispose();
        }
        float[] d = new float[l * h];
        for (int i = 0; i < d.length; i++) {
            d[i] = (masque.getRGB(i % l, i / l) >>> 24) > 127 ? 1e6f : 0;
        }
        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < l - 1; x++) {
                int i = y * l + x;
                d[i] = Math.min(d[i], Math.min(Math.min(d[i - 1], d[i - l]) + 1,
                        Math.min(d[i - l - 1], d[i - l + 1]) + 1.414f));
            }
        }
        for (int y = h - 2; y > 0; y--) {
            for (int x = l - 2; x > 0; x--) {
                int i = y * l + x;
                d[i] = Math.min(d[i], Math.min(Math.min(d[i + 1], d[i + l]) + 1,
                        Math.min(d[i + l - 1], d[i + l + 1]) + 1.414f));
            }
        }
        double r = Math.min(l, h) * 0.34;
        double[] z = new double[l * h];
        for (int i = 0; i < z.length; i++) {
            double px = (i % l - 2) / q + b.getX();
            double py = (i / l - 2) / q + b.getY();
            double t = Math.min(d[i] / r, 1);
            z[i] = r * 0.85 * Math.sqrt(t * (2 - t));
            for (double[] c : cuspides) {
                double e = Point2D.distance(px, py, c[0], c[1]) / (b.getWidth() * 0.17);
                z[i] += t * r * 0.45 * Math.exp(-e * e);
            }
            z[i] -= (creux.getRGB(i % l, i / l) >>> 24) / 255.0 * r * 0.4;
            if (cavite != null) {
                double e = cavite.distance(px, py) / rayonCavite;
                z[i] -= Math.max(0, 1 - e * e) * r * 0.7;
            }
        }
        double n0 = Math.sqrt(lx * lx + ly * ly + 0.56);
        double ax = lx / n0, ay = ly / n0, az = 0.75 / n0;
        double m0 = Math.sqrt(ax * ax + ay * ay + (az + 1) * (az + 1));
        BufferedImage image = new BufferedImage(l, h, BufferedImage.TYPE_INT_ARGB);
        int[] rgb = {base.getRed(), base.getGreen(), base.getBlue()};
        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < l - 1; x++) {
                int i = y * l + x;
                int alpha = masque.getRGB(x, y) >>> 24;
                if (alpha == 0) {
                    continue;
                }
                double nx = (z[i - 1] - z[i + 1]) / 2;
                double ny = (z[i - l] - z[i + l]) / 2;
                double n = Math.sqrt(nx * nx + ny * ny + 1);
                double diffus = Math.max(0, (nx * ax + ny * ay + az) / n);
                double reflet = Math.pow(Math.max(0, (nx * ax + ny * ay + az + 1) / (n * m0)), 40);
                double bord = Math.pow(1 - 1 / n, 1.6); // liseré lumineux, effet verre
                double fond = 1 - (creux.getRGB(x, y) >>> 24) / 255.0 * 0.45;
                if (cavite != null && cavite.distance((x - 2) / q + b.getX(), (y - 2) / q + b.getY()) < rayonCavite * 0.8) {
                    fond = 0.18;
                }
                int argb = (int) (alpha * 0.94) << 24;
                for (int k = 0; k < 3; k++) {
                    double v = rgb[k] * (0.16 + 0.82 * diffus) * fond + 255 * (bord * 0.7 + reflet * 0.85) * fond;
                    argb |= (int) Math.min(255, v) << (16 - 8 * k);
                }
                image.setRGB(x, y, argb);
            }
        }
        AffineTransform place = AffineTransform.getTranslateInstance(b.getX() - 2 / q, b.getY() - 2 / q);
        place.scale(1 / q, 1 / q);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(image, place, null);
    }

    static final class Arcade extends JComponent {
        private static final int[] DENTS = {18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28,
                48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38};
        private final Map<Integer, Shape> formes = new HashMap<>();
        private Map<Integer, Integer> etats = Map.of();
        private int choisie;

        Arcade(IntConsumer clic) {
            setPreferredSize(new Dimension(460, 560));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    formes.forEach((n, f) -> {
                        if (f.contains(e.getPoint())) {
                            clic.accept(n);
                        }
                    });
                }
            });
        }

        void montrer(Map<Integer, Integer> nouveaux, int selection) {
            etats = nouveaux;
            choisie = selection;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = lisse(g);
            int w = getWidth();
            int h = getHeight();
            double cx = w / 2.0;
            double cy = h / 2.0;
            g2.setPaint(new RadialGradientPaint((float) cx, (float) cy, Math.max(w, h) * 0.6f,
                    new float[]{0f, 1f}, new Color[]{new Color(0x1B2735), NUIT}));
            g2.fillRoundRect(0, 0, w, h, 16, 16);
            for (int x = 24; x < w; x += 36) {
                trait(g2, new Line2D.Double(x, 0, x, h), voile(Color.WHITE, 10), 1);
            }
            for (int y = 24; y < h; y += 36) {
                trait(g2, new Line2D.Double(0, y, w, y), voile(Color.WHITE, 10), 1);
            }
            trait(g2, new Line2D.Double(cx, 40, cx, h - 40), voile(Color.WHITE, 30), 1);
            trait(g2, new Line2D.Double(40, cy, w - 40, cy), voile(Color.WHITE, 30), 1);
            coins(g2, w, h);

            double haut = h / 2.0 / 1.47;
            double rx = Math.min(w * 0.34, haut * 0.74);
            Area anneau = new Area(new Ellipse2D.Double(cx - rx * 1.52, 8, rx * 3.04, h - 16));
            anneau.subtract(new Area(new Ellipse2D.Double(cx - rx * 1.2, cy - haut * 1.18, rx * 2.4, haut * 2.36)));
            g2.setColor(voile(Color.WHITE, 12));
            g2.fill(anneau);
            trait(g2, anneau, voile(Color.WHITE, 28), 1);
            arc(g2, 0, -1, cx, cy - haut * 0.12, rx, haut);
            arc(g2, 16, 1, cx, cy + haut * 0.12, rx, haut);
            g2.dispose();
        }

        private void coins(Graphics2D g2, int w, int h) {
            String[] noms = {"Q1", "Q2", "Q4", "Q3"};
            g2.setFont(getFont() == null ? new Font(Font.SANS_SERIF, Font.BOLD, 14) : getFont().deriveFont(Font.BOLD, 14f));
            for (int i = 0; i < 4; i++) {
                int sx = i % 2 == 0 ? 1 : -1;
                int sy = i < 2 ? 1 : -1;
                int x = sx > 0 ? 18 : w - 18;
                int y = sy > 0 ? 18 : h - 18;
                Path2D p = new Path2D.Double();
                p.moveTo(x, y + sy * 26);
                p.lineTo(x, y);
                p.lineTo(x + sx * 70, y);
                trait(g2, p, voile(CYAN, 110), 1.2f);
                g2.setColor(CYAN);
                g2.drawString(noms[i], sx > 0 ? x + 8 : x - 28, sy > 0 ? y + 20 : y - 10);
            }
        }

        private static double largeur(int rang) {
            return rang >= 6 ? 1.25 : rang >= 4 ? 1.0 : rang == 3 ? 0.88 : 0.8;
        }

        private void arc(Graphics2D g2, int debut, int sens, double cx, double base, double rx, double haut) {
            int n = 400;
            double[][] p = new double[n + 1][2];
            double[] long_ = new double[n + 1];
            Path2D courbe = new Path2D.Double();
            Path2D nerf = new Path2D.Double();
            for (int i = 0; i <= n; i++) {
                double u = (i * 2.0 / n - 1) * Math.PI / 2;
                p[i][0] = cx + rx * Math.sin(u);
                p[i][1] = base + sens * haut * Math.pow(Math.max(0, Math.cos(u)), 0.8);
                double nx = cx + rx * 0.66 * Math.sin(u);
                double ny = base + sens * haut * 0.76 * Math.pow(Math.max(0, Math.cos(u)), 0.8);
                if (i == 0) {
                    courbe.moveTo(p[i][0], p[i][1]);
                    nerf.moveTo(nx, ny);
                } else {
                    courbe.lineTo(p[i][0], p[i][1]);
                    nerf.lineTo(nx, ny);
                    long_[i] = long_[i - 1] + Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]);
                }
            }
            double unite = long_[n] / 16.5;
            lueur(g2, courbe, GLACE, (float) (unite * 2.3));
            trait(g2, courbe, voile(new Color(0x1D5E96), 120), (float) (unite * 1.55));
            lueur(g2, nerf, ROUGE, 8);
            trait(g2, nerf, voile(ROUGE, 190), 1.6f);

            double cumul = 0;
            int j = 1;
            for (int k = debut; k < debut + 16; k++) {
                int numero = DENTS[k];
                int rang = numero % 10;
                double milieu = cumul + largeur(rang) * unite / 2;
                cumul += largeur(rang) * unite;
                while (j < n - 1 && long_[j] < milieu) {
                    j++;
                }
                double angle = Math.atan2(p[j + 1][1] - p[j - 1][1], p[j + 1][0] - p[j - 1][0]);
                double x = p[j][0];
                double y = p[j][1];
                double ox = -sens * -Math.sin(angle);
                double oy = -sens * -Math.cos(angle);
                if (sens < 0) {
                    ox = Math.sin(angle);
                    oy = -Math.cos(angle);
                } else {
                    ox = -Math.sin(angle);
                    oy = Math.cos(angle);
                }
                trait(g2, new QuadCurve2D.Double(x - ox * unite * 1.5, y - oy * unite * 1.5,
                        x - ox * unite, y - oy * unite * 0.6, x, y), voile(ROUGE, 140), 1.2f);
                dent(g2, numero, x, y, angle, sens, largeur(rang) * unite * 0.95, unite * (rang >= 6 ? 1.28 : 1.18));
                g2.setColor(numero == choisie ? CYAN : new Color(0xAAB6C4));
                String t = String.valueOf(numero);
                g2.drawString(t, (float) (x + ox * unite * 1.55) - g2.getFontMetrics().stringWidth(t) / 2f,
                        (float) (y + oy * unite * 1.55) + 5);
            }
        }

        private static Area forme(int rang, double w, double h) {
            if (rang >= 4) {
                Area a = new Area(new RoundRectangle2D.Double(-w * 0.4, -h * 0.34, w * 0.8, h * 0.68, w * 0.3, w * 0.3));
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        double d = rang >= 6 ? 0.62 : 0.72;
                        a.add(new Area(new Ellipse2D.Double(sx * w * 0.19 - w * d / 2, sy * h * 0.2 - h * 0.3,
                                w * d, h * 0.6)));
                    }
                }
                return a;
            }
            Path2D s = new Path2D.Double();
            s.moveTo(-w / 2, h * 0.22);
            s.curveTo(-w / 2, h * 0.55, w / 2, h * 0.55, w / 2, h * 0.22);
            s.curveTo(w * 0.45, -h * 0.2, w * 0.25, -h / 2, 0, -h / 2);
            s.curveTo(-w * 0.25, -h / 2, -w * 0.45, -h * 0.2, -w / 2, h * 0.22);
            return new Area(s);
        }

        private void dent(Graphics2D g2, int numero, double x, double y, double angle, int sens, double w, double h) {
            AffineTransform t = AffineTransform.getTranslateInstance(x, y);
            t.rotate(angle);
            t.scale(1, sens);
            int rang = numero % 10;
            int etat = etats.getOrDefault(numero, 0);
            boolean elue = numero == choisie;
            Shape s = t.createTransformedShape(forme(rang, w, h));
            formes.put(numero, s);
            if (etat == 5) {
                g2.setColor(elue ? CYAN : BORD);
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]{4}, 0));
                g2.draw(s);
                return;
            }
            Color c = elue ? CYAN : TEINTES[etat];
            lueur(g2, s, c, elue ? 26 : 14);
            Path2D sillon = new Path2D.Double();
            if (rang >= 4) {
                sillon.moveTo(-w * 0.27, -h * 0.03);
                sillon.curveTo(-w * 0.1, h * 0.09, w * 0.08, -h * 0.09, w * 0.27, h * 0.02);
                sillon.moveTo(-w * 0.03, -h * 0.26);
                sillon.curveTo(w * 0.09, -h * 0.08, -w * 0.09, h * 0.08, w * 0.02, h * 0.26);
            } else {
                sillon.moveTo(-w * 0.24, h * 0.12);
                sillon.quadTo(0, h * 0.28, w * 0.24, h * 0.12);
            }
            double[][] cuspides = rang >= 6 ? new double[][]{{-.22, -.22}, {.22, -.22}, {-.22, .22}, {.22, .22}}
                    : rang >= 4 ? new double[][]{{0, -.23}, {0, .23}} : new double[][]{{0, .27}};
            for (double[] c2 : cuspides) {
                c2[0] *= w;
                c2[1] *= h;
            }
            // lumière fixe en haut à gauche de l'écran, ramenée dans le repère de la dent
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Graphics2D g3 = (Graphics2D) g2.create();
            g3.transform(t);
            volume(g3, forme(rang, w, h), c, -0.55 * cos - 0.65 * sin, (0.55 * sin - 0.65 * cos) * sens,
                    cuspides, sillon, etat == 1 ? new Point2D.Double(w * 0.15, -h * 0.12) : null, w * 0.2);
            g3.dispose();
            trait(g2, s, voile(new Color(0xD6F6FF), elue ? 230 : 110), elue ? 1.8f : 0.9f);
            if (elue) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        Point2D q = t.transform(new Point2D.Double(sx * w * 0.6, sy * h * 0.6), null);
                        Ellipse2D pt = new Ellipse2D.Double(q.getX() - 3.5, q.getY() - 3.5, 7, 7);
                        lueur(g2, pt, CYAN, 8);
                        g2.setColor(Color.WHITE);
                        g2.fill(pt);
                    }
                }
            }
        }
    }

    static final class Anatomie extends JComponent {
        private int etat;

        Anatomie() {
            setPreferredSize(new Dimension(276, 250));
        }

        void montrer(int nouvelEtat) {
            etat = nouvelEtat;
            repaint();
        }

        private static Path2D molaire() {
            Path2D p = new Path2D.Double();
            p.moveTo(140, 28);
            p.curveTo(165, 0, 212, 14, 202, 66);
            p.curveTo(196, 100, 184, 112, 184, 135);
            p.curveTo(188, 190, 180, 244, 166, 240);
            p.curveTo(152, 236, 158, 150, 140, 148);
            p.curveTo(122, 150, 128, 236, 114, 240);
            p.curveTo(100, 244, 92, 190, 96, 135);
            p.curveTo(96, 112, 84, 100, 78, 66);
            p.curveTo(68, 14, 115, 0, 140, 28);
            return p;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = lisse(g);
            g2.scale(0.9, 0.9);
            Path2D dent = molaire();
            for (int cote = 0; cote < 2; cote++) {
                Path2D gencive = new Path2D.Double();
                gencive.moveTo(cote == 0 ? 56 : 224, 150);
                gencive.curveTo(cote == 0 ? 74 : 206, 146, cote == 0 ? 78 : 202, 110, cote == 0 ? 96 : 184, 124);
                lueur(g2, gencive, ROUGE, 18);
                trait(g2, gencive, new Color(0xC9566B), 7);
            }
            Color c = etat == 0 ? CYAN : TEINTES[etat == 1 ? 0 : etat];
            lueur(g2, dent, c, 22);
            volume(g2, dent, new Color(0x6FE3F0), -0.55, -0.65, new double[][]{{115, 30}, {166, 30}},
                    new Path2D.Double(), null, 0);
            trait(g2, dent, Color.WHITE, 1.2f);
            AffineTransform t = AffineTransform.getTranslateInstance(140, 130);
            t.scale(0.72, 0.76);
            t.translate(-140, -130);
            Shape dentine = t.createTransformedShape(dent);
            g2.setColor(new Color(0x3A1E33));
            g2.fill(dentine);
            Shape ancien = g2.getClip();
            g2.clip(dentine);
            for (int x = 70; x < 220; x += 6) {
                trait(g2, new QuadCurve2D.Double(x, 40, 140, 100, x, 230), voile(new Color(0xF2A0A8), 70), 1);
            }
            g2.setClip(ancien);
            Path2D pulpe = new Path2D.Double();
            pulpe.moveTo(114, 68);
            pulpe.curveTo(126, 88, 132, 58, 140, 74);
            pulpe.curveTo(150, 58, 156, 90, 167, 68);
            pulpe.curveTo(170, 120, 158, 140, 168, 224);
            pulpe.curveTo(154, 160, 160, 126, 140, 126);
            pulpe.curveTo(120, 126, 126, 160, 112, 224);
            pulpe.curveTo(122, 140, 110, 120, 114, 68);
            lueur(g2, pulpe, ROUGE, 12);
            g2.setColor(ROUGE);
            g2.fill(pulpe);
            for (int s = -1; s <= 1; s += 2) {
                trait(g2, new CubicCurve2D.Double(140, 100, 140 + s * 30, 130, 140 + s * 16, 190, 140 + s * 30, 248),
                        new Color(0xFF8A96), 1.3f);
                trait(g2, new CubicCurve2D.Double(140 + s * 8, 108, 140 + s * 14, 160, 140 + s * 36, 200,
                        140 + s * 24, 248), new Color(0x4DB8FF), 1f);
            }
            if (etat == 1 || etat == 3 || etat == 4) {
                Shape zone = etat == 4 ? new Arc2D.Double(84, 8, 112, 70, 0, 180, Arc2D.CHORD)
                        : new Ellipse2D.Double(160, 26, 30, 24);
                lueur(g2, zone, etat == 1 ? ROUGE : TEINTES[etat], 10);
                g2.setColor(etat == 1 ? new Color(0x2A1210) : TEINTES[etat]);
                g2.fill(zone);
            }
            String[] noms = {"Émail", "Dentine", "Pulpe", "Nerf", "Racine"};
            int[][] r = {{48, 90}, {82, 108}, {114, 134}, {168, 120}, {212, 108}};
            for (int i = 0; i < noms.length; i++) {
                g2.setColor(new Color(0xC5D0DC));
                g2.drawString(noms[i], 0, r[i][0] + 4);
                trait(g2, new Line2D.Double(48, r[i][0], r[i][1], r[i][0]), voile(Color.WHITE, 90), 1);
            }
            for (int[] b : new int[][]{{14, 130}, {142, 244}}) {
                Path2D acc = new Path2D.Double();
                acc.moveTo(214, b[0]);
                acc.lineTo(220, b[0]);
                acc.lineTo(220, b[1]);
                acc.lineTo(214, b[1]);
                trait(g2, acc, voile(Color.WHITE, 110), 1);
                g2.setColor(b[0] < 100 ? Color.WHITE : GLACE);
                g2.drawString(b[0] < 100 ? "Couronne" : "Racine", 224, (b[0] + b[1]) / 2);
            }
            g2.dispose();
        }
    }

    /** Profondeurs de poche des huit dents du quadrant choisi. */
    static final class Courbe extends JComponent {
        private int[] mm = new int[8];

        Courbe() {
            setPreferredSize(new Dimension(90, 34));
            setToolTipText("Poches mesurées du quadrant (dents 1 à 8)");
        }

        void montrer(int[] valeurs) {
            mm = valeurs;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = lisse(g);
            Path2D p = new Path2D.Double();
            for (int i = 0; i < 8; i++) {
                double x = 3 + i * (getWidth() - 6) / 7.0;
                double y = getHeight() - 4 - mm[i] * (getHeight() - 8) / 15.0;
                trait(g2, new Line2D.Double(x, 0, x, getHeight()), BORD, 1);
                if (i == 0) {
                    p.moveTo(x, y);
                } else {
                    p.lineTo(x, y);
                }
            }
            lueur(g2, p, CYAN, 8);
            trait(g2, p, CYAN, 1.6f);
            g2.dispose();
        }
    }

    static final class Interrupteur extends JToggleButton {
        Interrupteur() {
            setPreferredSize(new Dimension(40, 22));
            setContentAreaFilled(false);
            setBorderPainted(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = lisse(g);
            int y = getHeight() / 2 - 10;
            g2.setColor(isSelected() ? new Color(0x17868F) : BORD);
            g2.fillRoundRect(1, y, 38, 20, 20, 20);
            Ellipse2D rond = new Ellipse2D.Double(isSelected() ? 21 : 3, y + 2, 16, 16);
            if (isSelected()) {
                lueur(g2, rond, CYAN, 10);
            }
            g2.setColor(isSelected() ? CYAN : new Color(0x8895A5));
            g2.fill(rond);
            g2.dispose();
        }
    }

    static final class Bouton extends JButton {
        private final boolean plein;

        Bouton(String texte, boolean plein) {
            super(texte);
            this.plein = plein;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setMargin(new Insets(0, 0, 0, 0));
            setForeground(plein ? NUIT : Color.WHITE);
            setPreferredSize(new Dimension(200, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = lisse(g);
            Shape s = new RoundRectangle2D.Double(3, 3, getWidth() - 6, getHeight() - 6, 10, 10);
            if (plein && isEnabled()) {
                lueur(g2, s, CYAN, 8);
                g2.setColor(CYAN);
                g2.fill(s);
            } else {
                trait(g2, s, isFocusOwner() ? CYAN : BORD, 1.2f);
            }
            setForeground(plein && isEnabled() ? NUIT : Color.WHITE);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
