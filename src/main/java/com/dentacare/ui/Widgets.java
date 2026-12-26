package com.dentacare.ui;

import com.dentacare.model.RendezVous;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Composants graphiques du tableau de bord (maquette « Bdentist ») : jauge, graphique, frise, anneaux, carte vocale. */
final class Widgets {

    private Widgets() {
    }

    // ------------------------------------------------------------------ outils communs

    static Color bleu() {
        return Theme.accent();
    }

    static Color bleuClair() {
        return Theme.isSombre() ? new Color(0x27437A) : Theme.BLEU_CLAIR;
    }

    static Color piste() {
        return Theme.isSombre() ? new Color(0x2A313C) : new Color(0xDEDEDE);
    }

    static Font police(float taille) {
        return UIManager.getFont("Label.font").deriveFont(Font.PLAIN, taille);
    }

    static Font gras(float taille) {
        return Theme.semiGras(UIManager.getFont("Label.font"), taille);
    }

    static Graphics2D g2(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    static String initiales(String nomComplet) {
        String[] mots = nomComplet.trim().split("\\s+");
        String a = mots[0].isEmpty() ? "?" : mots[0].substring(0, 1);
        String b = mots.length > 1 ? mots[mots.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase(Locale.ROOT);
    }

    private static final Color[] PASTELS = {new Color(0xF2B9A0), new Color(0xC9A0DC), new Color(0x9AB8E8),
            new Color(0xF0C46B), new Color(0x8FD1B1), new Color(0xE79AB0)};

    static Color pastel(String nom) {
        return PASTELS[Math.floorMod(nom.hashCode(), PASTELS.length)];
    }

    private static void centrer(Graphics2D g2, String texte, double cx, double baseline) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(texte, (float) (cx - fm.stringWidth(texte) / 2.0), (float) baseline);
    }

    private static void avatar(Graphics2D g2, String nom, int x, int y, int d, Color bordure) {
        g2.setColor(bordure);
        g2.fill(new Ellipse2D.Double(x - 2, y - 2, d + 4, d + 4));
        g2.setColor(pastel(nom));
        g2.fill(new Ellipse2D.Double(x, y, d, d));
        g2.setColor(new Color(0x2B2B2B));
        g2.setFont(gras(d * 0.4f));
        centrer(g2, initiales(nom), x + d / 2.0, y + d / 2.0 + g2.getFontMetrics().getAscent() / 2.0 - 2);
    }

    // ------------------------------------------------------------------ pastille de variation

    /** Pastille « ↑ +2,4 % ce mois » : vert citron si positive, rouge si négative. */
    static final class Delta extends JComponent {
        private String texte = "";
        private boolean positif = true;

        Delta(String texte, boolean positif) {
            set(texte, positif);
        }

        void set(String texte, boolean positif) {
            this.texte = texte;
            this.positif = positif;
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(police(11f));
            return new Dimension(24 + fm.stringWidth(texte) + 10, 22);
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int h = getHeight();
            Color fond = positif ? (Theme.isSombre() ? new Color(0x56701F) : Theme.VERT_PASTILLE)
                    : (Theme.isSombre() ? new Color(0x8C2F34) : new Color(0xF0605D));
            g2.setColor(fond);
            g2.fillRoundRect(0, 0, getWidth(), h, h, h);
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(3, 3, h - 6, h - 6));
            setForeground(new Color(0x202020));
            new Icones(positif ? Icones.Type.FLECHE_HAUT : Icones.Type.FLECHE_BAS, 11).paintIcon(this, g2, 8, 6);
            g2.setColor(positif && !Theme.isSombre() ? new Color(0x2B3A0A) : (Theme.isSombre() ? Color.WHITE : new Color(0x4A0D0D)));
            g2.setFont(police(11f));
            g2.drawString(texte, 24, h / 2 + g2.getFontMetrics().getAscent() / 2 - 2);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ jauge de satisfaction

    /** Demi-cercle en dégradé rouge → vert citron, note au centre. */
    static final class JaugeAvis extends JComponent {
        private double note;
        private final Delta pastille = new Delta("+0,0 ce mois", true);
        private String legende = "";

        JaugeAvis() {
            setPreferredSize(new Dimension(320, 170));
        }

        void set(double note, String variation, boolean positive, String legende) {
            this.note = Math.max(0, Math.min(5, note));
            pastille.set(variation, positive);
            this.legende = legende;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int w = getWidth();
            int h = getHeight();
            double ep = Math.max(30, Math.min(w * 0.17, h * 0.27));
            double cy = h - ep / 2 - 2;
            double rm = Math.min(w / 2.0 - ep / 2 - 4, cy - ep / 2 - 2);
            double cx = w / 2.0;
            Shape piste = new Arc2D.Double(cx - rm, cy - rm, 2 * rm, 2 * rm, 180, -180, Arc2D.OPEN);
            g2.setStroke(new BasicStroke((float) ep, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(piste());
            g2.draw(piste);
            g2.setPaint(new LinearGradientPaint((float) (cx - rm), 0f, (float) (cx + rm), 0f,
                    new float[]{0f, 0.42f, 0.72f, 1f},
                    new Color[]{new Color(0xF0585A), new Color(0xF8A04C), new Color(0xFFD95C), new Color(0xD2EC55)}));
            g2.draw(new Arc2D.Double(cx - rm, cy - rm, 2 * rm, 2 * rm, 180, -180 * note / 5.0, Arc2D.OPEN));

            // petit carré arrondi « fantôme » au bout de l'arc, comme sur la maquette
            Graphics2D d = (Graphics2D) g2.create();
            d.translate(cx + rm * 0.97, cy + ep * 0.05);
            d.rotate(Math.toRadians(-8));
            d.setColor(alpha(Theme.surface(), 235));
            d.fill(new RoundRectangle2D.Double(-ep * 0.65, -ep * 0.65, ep * 1.3, ep * 1.3, 22, 22));
            d.setStroke(new BasicStroke(1f));
            d.setColor(alpha(Theme.bordure(), 160));
            d.draw(new RoundRectangle2D.Double(-ep * 0.65, -ep * 0.65, ep * 1.3, ep * 1.3, 22, 22));
            d.dispose();

            double interieur = rm - ep / 2;
            g2.setColor(Theme.texte());
            g2.setFont(police((float) Math.min(46, interieur * 0.5)));
            String n = String.format(Locale.FRANCE, "%.1f", note);
            FontMetrics fm = g2.getFontMetrics();
            double base = cy - interieur * 0.42;
            int largeurN = fm.stringWidth(n);
            g2.setFont(police(14f));
            int largeurS = g2.getFontMetrics().stringWidth("/5");
            double x0 = cx - (largeurN + largeurS) / 2.0;
            g2.setFont(police((float) Math.min(46, interieur * 0.5)));
            g2.drawString(n, (float) x0, (float) base);
            g2.setFont(police(14f));
            g2.setColor(Theme.texteSecondaire());
            g2.drawString("/5", (float) (x0 + largeurN + 2), (float) base);

            Dimension pd = pastille.getPreferredSize();
            pastille.setBounds(0, 0, pd.width, pd.height);
            Graphics gp = g2.create((int) (cx - pd.width / 2.0), (int) (base + 14), pd.width, pd.height);
            pastille.paint(gp);
            gp.dispose();

            g2.setFont(police(13f));
            g2.setColor(Theme.texteSecondaire());
            centrer(g2, legende, cx, base + 14 + pd.height + 22);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ graphique financier

    /** Barres arrondies : toutes en bleu clair, la dernière en bleu vif avec une bulle de valeur. */
    static final class GraphiqueFinance extends JComponent {
        private String[] mois = new String[0];
        private double[] valeurs = new double[0];
        private String bulle = "";

        void set(String[] mois, double[] valeurs, String bulle) {
            this.mois = mois;
            this.valeurs = valeurs;
            this.bulle = bulle;
            repaint();
        }

        private static double pasNet(double x) {
            if (x <= 0) {
                return 1;
            }
            double mag = Math.pow(10, Math.floor(Math.log10(x)));
            double n = x / mag;
            return (n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10) * mag;
        }

        private static String axe(double v) {
            return v >= 1000 ? Math.round(v / 1000) + "K" : String.valueOf(Math.round(v));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int w = getWidth();
            int h = getHeight();
            int gauche = 46;
            int bas = h - 26;
            int haut = 40;
            double max = 0;
            for (double v : valeurs) {
                max = Math.max(max, v);
            }
            double pas = pasNet(max / 2);
            double sommet = pas * 2;
            g2.setFont(police(12f));
            for (int i = 0; i <= 2; i++) {
                int y = (int) (bas - (bas - haut) * (i / 2.0));
                g2.setColor(Theme.texteSecondaire());
                g2.drawString(axe(pas * i), 0, y + 4);
                g2.setColor(alpha(Theme.texteSecondaire(), 70));
                g2.setStroke(i == 0 ? new BasicStroke(1f) : pointille());
                g2.drawLine(gauche, y, w, y);
            }
            g2.setStroke(new BasicStroke(1f));
            int n = Math.max(1, valeurs.length);
            double fente = (w - gauche - 6) / (double) n;
            double largeur = Math.min(66, fente * 0.74);
            for (int i = 0; i < valeurs.length; i++) {
                double cx = gauche + 6 + fente * i + fente / 2;
                double hauteur = Math.max(10, (valeurs[i] / sommet) * (bas - haut));
                boolean derniere = i == valeurs.length - 1;
                g2.setColor(derniere ? bleu() : bleuClair());
                g2.fill(new RoundRectangle2D.Double(cx - largeur / 2, bas - hauteur, largeur, hauteur, 26, 26));
                g2.setColor(Theme.texteSecondaire());
                g2.setFont(police(12f));
                String libelleMois = mois[i];
                while (libelleMois.length() > 3 && g2.getFontMetrics().stringWidth(libelleMois) > fente - 4) {
                    libelleMois = libelleMois.substring(0, libelleMois.length() - 1);
                }
                centrer(g2, libelleMois, cx, h - 6);
                if (derniere && !bulle.isEmpty()) {
                    g2.setFont(police(12.5f));
                    int bw = g2.getFontMetrics().stringWidth(bulle) + 30;
                    double by = Math.max(2, bas - hauteur - 40);
                    double bx = Math.min(cx - bw / 2.0, w - bw - 2);
                    g2.setColor(bleu());
                    g2.fill(new RoundRectangle2D.Double(bx, by, bw, 30, 30, 30));
                    g2.setColor(Theme.surAccent());
                    centrer(g2, bulle, bx + bw / 2.0, by + 20);
                }
            }
            g2.dispose();
        }

        private static BasicStroke pointille() {
            return new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{3f, 5f}, 0f);
        }
    }

    // ------------------------------------------------------------------ barre segmentée

    /** « Soignés / Récurrents / Nouveaux » : trois segments proportionnels. */
    static final class BarreSegmentee extends JComponent {
        private final String[] titres;
        private final double[] parts = {1, 1, 1};

        BarreSegmentee(String... titres) {
            this.titres = titres;
            setPreferredSize(new Dimension(300, 74));
        }

        void set(double a, double b, double c) {
            double total = a + b + c;
            if (total <= 0) {
                parts[0] = parts[1] = parts[2] = 1.0 / 3;
            } else {
                double[] brut = {a / total, b / total, c / total};
                double somme = 0;
                for (int i = 0; i < 3; i++) {
                    parts[i] = Math.max(0.1, brut[i]);
                    somme += parts[i];
                }
                for (int i = 0; i < 3; i++) {
                    parts[i] /= somme;
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int w = getWidth() - 1;
            int y = 26;
            int hb = Math.min(48, getHeight() - y - 2);
            double x = 0;
            Shape tout = new RoundRectangle2D.Double(0, y, w, hb, hb, hb);
            Color[] couleurs = {bleu(), bleuClair(), Theme.surface()};
            for (int i = 0; i < 3; i++) {
                double lw = parts[i] * w;
                java.awt.geom.Area zone = new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(x + (i > 0 ? 2 : 0), y, lw - (i > 0 ? 2 : 0), hb));
                zone.intersect(new java.awt.geom.Area(tout));
                g2.setColor(couleurs[i]);
                g2.fill(zone);
                x += lw;
            }
            g2.setColor(alpha(Theme.texteSecondaire(), 120));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Double(parts[0] * w + parts[1] * w + 2, y, parts[2] * w - 2, hb, hb, hb));
            g2.setFont(police(11.5f));
            x = 0;
            for (int i = 0; i < 3; i++) {
                g2.setColor(alpha(Theme.texteSecondaire(), 130));
                g2.drawLine((int) x + (i == 0 ? 2 : 0), 6, (int) x + (i == 0 ? 2 : 0), y - 2);
                g2.setColor(Theme.texte());
                g2.drawString(titres[i], (int) x + 8, 16);
                x += parts[i] * w;
            }
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ pile d'avatars

    /** Trois avatars (initiales) qui se chevauchent + pastille sombre avec flèche. */
    static final class AvatarPile extends JComponent {
        private List<String> noms = new ArrayList<>();
        private final Runnable action;

        AvatarPile(Runnable action) {
            this.action = action;
            setPreferredSize(new Dimension(92, 36));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (AvatarPile.this.action != null) {
                        AvatarPile.this.action.run();
                    }
                }
            });
        }

        void set(List<String> noms) {
            this.noms = new ArrayList<>(noms);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int d = 28;
            int x = 2;
            for (int i = 0; i < 3; i++) {
                String nom = i < noms.size() ? noms.get(i) : "·";
                if (i < noms.size()) {
                    avatar(g2, nom, x, 2, d, Theme.surface());
                } else {
                    g2.setColor(Theme.surface());
                    g2.fill(new Ellipse2D.Double(x - 2, 0, d + 4, d + 4));
                    g2.setColor(piste());
                    g2.fill(new Ellipse2D.Double(x, 2, d, d));
                }
                x += 19;
            }
            g2.setColor(Theme.surface());
            g2.fill(new Ellipse2D.Double(x - 2, 0, d + 4, d + 4));
            g2.setColor(Theme.isSombre() ? new Color(0x3A4250) : new Color(0x1C1C1C));
            g2.fill(new Ellipse2D.Double(x, 2, d, d));
            setForeground(Color.WHITE);
            new Icones(Icones.Type.FLECHE_NE, 14).paintIcon(this, g2, x + 7, 9);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ frise des rendez-vous

    /** Rendez-vous du jour : heure courante en pastille bleue, un rendez-vous = une pilule avec avatar. */
    static final class FriseJour extends JComponent {
        private static final int DEBUT = 8;
        private static final int FIN = 17;
        private static final int VOIE = 48;
        private static final int MARGE = 14;
        private List<RendezVous> rdvs = new ArrayList<>();

        void set(List<RendezVous> liste) {
            rdvs = new ArrayList<>(liste);
            rdvs.sort(Comparator.comparing(RendezVous::getDateHeure));
            revalidate();
            repaint();
        }

        private double pxParMinute(int largeur) {
            return (largeur - 2 * MARGE - 30) / ((FIN - DEBUT) * 60.0);
        }

        /** Place chaque pilule (x, largeur, voie) : deux pilules qui se chevauchent à l'écran sont empilées. */
        private int[][] placer(int largeur, FontMetrics fm) {
            double px = pxParMinute(largeur);
            int[][] res = new int[rdvs.size()][3];
            List<Integer> finsVoie = new ArrayList<>();
            for (int i = 0; i < rdvs.size(); i++) {
                RendezVous r = rdvs.get(i);
                LocalTime t = r.getDateHeure().toLocalTime();
                int minutes = Math.max(0, (t.getHour() - DEBUT) * 60 + t.getMinute());
                int x = MARGE + 12 + (int) (minutes * px);
                int tw = 0;
                for (String m : r.getPatient().getNomComplet().split("\\s+", 2)) {
                    tw = Math.max(tw, fm.stringWidth(m));
                }
                int pw = Math.max((int) (r.getDureeMinutes() * px), tw + 78);
                pw = Math.max(60, Math.min(pw, largeur - x - 4));
                int voie = 0;
                while (voie < finsVoie.size() && finsVoie.get(voie) + 8 > x) {
                    voie++;
                }
                if (voie == finsVoie.size()) {
                    finsVoie.add(x + pw);
                } else {
                    finsVoie.set(voie, x + pw);
                }
                res[i] = new int[]{x, pw, voie};
            }
            return res;
        }

        @Override
        public Dimension getPreferredSize() {
            int largeur = getWidth() > 0 ? getWidth() : 420;
            int voies = 2;
            for (int[] p : placer(largeur, getFontMetrics(police(12.5f)))) {
                voies = Math.max(voies, p[2] + 1);
            }
            return new Dimension(300, 70 + voies * VOIE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int w = getWidth();
            int h = getHeight();
            double px = pxParMinute(w);
            int heureActuelle = LocalTime.now().getHour();
            g2.setFont(police(12.5f));
            FontMetrics fm = g2.getFontMetrics();
            for (int hr = DEBUT; hr <= FIN; hr++) {
                int x = MARGE + (int) ((hr - DEBUT) * 60 * px);
                g2.setColor(alpha(Theme.texteSecondaire(), 55));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(x + 12, 46, x + 12, h - 24);
                String e = hr + "h";
                int tw = fm.stringWidth(e);
                if (hr == heureActuelle) {
                    g2.setColor(bleu());
                    g2.fillRoundRect(x + 12 - tw / 2 - 12, 6, tw + 24, 28, 28, 28);
                    g2.setColor(Theme.surAccent());
                } else {
                    g2.setColor(Theme.texteSecondaire());
                }
                g2.drawString(e, x + 12 - tw / 2, 25);
            }
            int[][] places = placer(w, fm);
            for (int i = 0; i < rdvs.size(); i++) {
                RendezVous r = rdvs.get(i);
                String nom = r.getPatient().getNomComplet();
                String[] parties = nom.split("\\s+", 2);
                int x = places[i][0];
                int pw = places[i][1];
                int y = 56 + places[i][2] * VOIE;
                g2.setColor(bleu());
                g2.fillRoundRect(x, y, pw, 40, 40, 40);
                g2.setColor(Theme.surAccent());
                g2.setFont(police(12f));
                if (parties.length == 2) {
                    g2.drawString(parties[0], x + 14, y + 17);
                    g2.drawString(parties[1], x + 14, y + 32);
                } else {
                    g2.drawString(parties[0], x + 14, y + 25);
                }
                avatar(g2, nom, x + pw - 38, y + 4, 32, Color.WHITE);
            }
            LocalTime now = LocalTime.now();
            int m = (now.getHour() - DEBUT) * 60 + now.getMinute();
            double fraction = Math.max(0, Math.min(1, m / ((FIN - DEBUT) * 60.0)));
            if (m >= 0 && m <= (FIN - DEBUT) * 60) {
                int x = MARGE + 12 + (int) (m * px);
                g2.setColor(bleu());
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 3f}, 0f));
                g2.drawLine(x, 40, x, h - 24);
            }
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(piste());
            g2.fillRoundRect(0, h - 10, w, 6, 6, 6);
            g2.setColor(bleu());
            g2.fillRoundRect(0, h - 10, Math.max(40, (int) (w * fraction * 0.6)), 6, 6, 6);
            if (rdvs.isEmpty()) {
                g2.setColor(Theme.texteSecondaire());
                g2.setFont(police(13f));
                centrer(g2, "Aucun rendez-vous aujourd'hui", w / 2.0, h / 2.0 + 14);
            }
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ anneaux d'utilisation

    /** Anneau de progression avec icône au centre, valeur « 76/100 % » et libellé dessous. */
    static final class AnneauStat extends JComponent {
        private final Icones.Type icone;
        private final String libelle;
        private double pct;
        private boolean dispo = true;

        AnneauStat(Icones.Type icone, String libelle) {
            this.icone = icone;
            this.libelle = libelle;
            setPreferredSize(new Dimension(110, 160));
        }

        void set(double pct, boolean dispo) {
            this.pct = Math.max(0, Math.min(100, pct));
            this.dispo = dispo;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int w = getWidth();
            int d = Math.min(w - 12, 84);
            int x = (w - d) / 2;
            int y = 6;
            g2.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(piste());
            g2.draw(new Ellipse2D.Double(x, y, d, d));
            g2.setColor(bleu());
            g2.draw(new Arc2D.Double(x, y, d, d, 90, -360 * pct / 100.0, Arc2D.OPEN));
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(Theme.surface());
            g2.fill(new Ellipse2D.Double(x + d / 2.0 - 17, y + d / 2.0 - 17, 34, 34));
            g2.setColor(alpha(Theme.bordure(), 200));
            g2.draw(new Ellipse2D.Double(x + d / 2.0 - 17, y + d / 2.0 - 17, 34, 34));
            setForeground(Theme.texteSecondaire());
            new Icones(icone, 18).paintIcon(this, g2, x + d / 2 - 9, y + d / 2 - 9);

            String v = dispo ? String.valueOf(Math.round(pct)) : "—";
            g2.setFont(police(28f));
            int vw = g2.getFontMetrics().stringWidth(v);
            g2.setFont(police(12f));
            int sw = dispo ? g2.getFontMetrics().stringWidth("/100%") : 0;
            int x0 = (w - vw - sw - 2) / 2;
            g2.setFont(police(28f));
            g2.setColor(Theme.texte());
            g2.drawString(v, x0, y + d + 38);
            if (dispo) {
                g2.setFont(police(12f));
                g2.setColor(Theme.texteSecondaire());
                g2.drawString("/100%", x0 + vw + 2, y + d + 38);
            }
            g2.setFont(police(13f));
            g2.setColor(Theme.texteSecondaire());
            centrer(g2, libelle, w / 2.0, y + d + 58);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ carte « assistant vocal »

    /** Carte bleue avec bulles de verre, message de bienvenue et trois boutons ronds. */
    static final class CarteVocale extends JPanel {
        private final Bulle bulle;

        CarteVocale(String titre, String message, Runnable clavier, Runnable micro, Runnable image) {
            super(new java.awt.BorderLayout(0, 14));
            setOpaque(false);
            setBorder(new EmptyBorder(24, 24, 22, 24));
            javax.swing.JLabel t = new javax.swing.JLabel(titre);
            t.setFont(police(18f));
            t.setForeground(Color.WHITE);
            add(t, java.awt.BorderLayout.NORTH);
            bulle = new Bulle(message);
            JPanel centre = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
            centre.setOpaque(false);
            centre.add(bulle);
            add(centre, java.awt.BorderLayout.CENTER);
            JPanel boutons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 12, 0));
            boutons.setOpaque(false);
            boutons.add(new Rond(Icones.Type.CLAVIER, false, clavier));
            boutons.add(new Rond(Icones.Type.MICRO, true, micro));
            boutons.add(new Rond(Icones.Type.IMAGE, false, image));
            add(boutons, java.awt.BorderLayout.SOUTH);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int w = getWidth() - 1;
            int h = getHeight() - 3;
            Shape forme = new RoundRectangle2D.Double(0, 0, w, h, 36, 36);
            g2.setPaint(new GradientPaint(0, 0, bleu(), w, h, Theme.isSombre() ? new Color(0x1E56C8) : new Color(0x0852E0)));
            g2.fill(forme);
            g2.clip(forme);
            verre(g2, w * 0.78, h * 0.52, Math.min(w, h) * 0.30);
            verre(g2, w * 0.97, h * 0.88, Math.min(w, h) * 0.26);
            verre(g2, w * 0.60, h * 0.96, Math.min(w, h) * 0.07);
            g2.dispose();
            super.paintComponent(g);
        }

        private static void verre(Graphics2D g2, double cx, double cy, double r) {
            g2.setPaint(new RadialGradientPaint(new java.awt.geom.Point2D.Double(cx - r * 0.35, cy - r * 0.4), (float) (r * 1.5),
                    new java.awt.geom.Point2D.Double(cx - r * 0.35, cy - r * 0.4),
                    new float[]{0f, 0.45f, 1f},
                    new Color[]{new Color(255, 255, 255, 210), new Color(150, 195, 255, 120), new Color(40, 110, 255, 30)},
                    java.awt.MultipleGradientPaint.CycleMethod.NO_CYCLE));
            g2.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            g2.setColor(new Color(255, 255, 255, 90));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        }
    }

    private static final class Bulle extends JComponent {
        private final String texte;

        Bulle(String texte) {
            this.texte = texte;
            setPreferredSize(new Dimension(170, 76));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 26, 26));
            g2.setColor(new Color(0x202020));
            g2.setFont(police(13.5f));
            FontMetrics fm = g2.getFontMetrics();
            int y = 24;
            StringBuilder ligne = new StringBuilder();
            for (String mot : texte.split(" ")) {
                if (fm.stringWidth(ligne + mot) > getWidth() - 30 && ligne.length() > 0) {
                    g2.drawString(ligne.toString().trim(), 16, y);
                    y += fm.getHeight() - 1;
                    ligne.setLength(0);
                }
                ligne.append(mot).append(' ');
            }
            g2.drawString(ligne.toString().trim(), 16, y);
            g2.dispose();
        }
    }

    private static final class Rond extends JButton {
        private final Icones.Type type;
        private final boolean plein;

        Rond(Icones.Type type, boolean plein, Runnable action) {
            this.type = type;
            this.plein = plein;
            setPreferredSize(new Dimension(46, 46));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> {
                if (action != null) {
                    action.run();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            g2.setColor(plein ? Color.WHITE : new Color(255, 255, 255, getModel().isRollover() ? 70 : 45));
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            setForeground(plein ? bleu() : Color.WHITE);
            new Icones(type, 20).paintIcon(this, g2, (getWidth() - 20) / 2, (getHeight() - 20) / 2);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ boutons et puces d'en-tête

    /** Bouton arrondi bleu vif avec icône (maquette : « Ajouter un patient », etc.). */
    static final class BoutonPilule extends JButton {
        private final Icones icone;

        BoutonPilule(String texte, Icones.Type type) {
            super(texte);
            icone = new Icones(type, 18);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(police(14f));
            setForeground(Color.WHITE);
        }

        @Override
        public void updateUI() {
            super.updateUI();
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFont(police(14f));
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(police(14f));
            return new Dimension(fm.stringWidth(getText()) + 18 + 10 + 40, 46);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            g2.setColor(getModel().isPressed() ? new Color(0x063A9E) : getModel().isRollover() ? new Color(0x0849C4) : Theme.isSombre() ? new Color(0x2F6FE0) : Theme.BLEU_VIF);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            setForeground(Color.WHITE);
            icone.paintIcon(this, g2, 20, (getHeight() - 18) / 2);
            g2.setColor(Color.WHITE);
            g2.setFont(police(14f));
            g2.drawString(getText(), 46, getHeight() / 2 + g2.getFontMetrics().getAscent() / 2 - 2);
            g2.dispose();
        }
    }

    /** Puce de date : numéro du jour dans un rond sombre + « Lundi, juin ». */
    static final class ChipDate extends JComponent {
        private final String jour;
        private final String ligne1;
        private final String ligne2;

        ChipDate(String jour, String ligne1, String ligne2) {
            this.jour = jour;
            this.ligne1 = ligne1;
            this.ligne2 = ligne2;
            setPreferredSize(new Dimension(130, 46));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            int h = getHeight();
            g2.setColor(Theme.surface());
            g2.fillRoundRect(0, 0, getWidth(), h, h, h);
            g2.setColor(Theme.isSombre() ? new Color(0x3A4250) : new Color(0x2A2A2A));
            g2.fillOval(3, 3, h - 6, h - 6);
            g2.setColor(Color.WHITE);
            g2.setFont(police(16f));
            centrer(g2, jour, h / 2.0, h / 2.0 + 6);
            g2.setColor(Theme.texte());
            g2.setFont(police(13f));
            g2.drawString(ligne1, h + 6, 20);
            g2.setColor(Theme.texteSecondaire());
            g2.setFont(police(12f));
            g2.drawString(ligne2, h + 6, 34);
            g2.dispose();
        }
    }

    /** Rond à contour fin contenant une icône (coin des cartes de chiffres). */
    static final class RondIcone extends JComponent {
        private final Icones icone;

        RondIcone(Icones.Type type) {
            icone = new Icones(type, 20);
            setPreferredSize(new Dimension(46, 46));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = g2(g);
            g2.setColor(alpha(Theme.texteSecondaire(), 70));
            g2.setStroke(new BasicStroke(1f));
            g2.drawOval(0, 0, 44, 44);
            setForeground(Theme.texte());
            icone.paintIcon(this, g2, 12, 12);
            g2.dispose();
        }
    }
}
