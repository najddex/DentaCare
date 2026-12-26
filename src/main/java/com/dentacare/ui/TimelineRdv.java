package com.dentacare.ui;

import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutRdv;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Frise horaire de la journée (08:00 – 17:00) : un rendez-vous = une pastille positionnée selon son heure. */
final class TimelineRdv extends JComponent {

    private static final int DEBUT = 8;
    private static final int FIN = 17;
    private static final int HAUTEUR_VOIE = 44;

    private List<RendezVous> rdvs = new ArrayList<>();

    void set(List<RendezVous> liste) {
        rdvs = new ArrayList<>(liste);
        rdvs.sort(Comparator.comparing(RendezVous::getDateHeure));
        setPreferredSize(new Dimension(300, 60 + voies() * HAUTEUR_VOIE));
        revalidate();
        repaint();
    }

    private int voies() {
        return Math.max(1, affecterVoies().stream().mapToInt(Integer::intValue).max().orElse(0) + 1);
    }

    /** Voie de chaque rendez-vous : on empile quand deux pastilles se chevauchent. */
    private List<Integer> affecterVoies() {
        List<LocalDateTime> finDeVoie = new ArrayList<>();
        List<Integer> voies = new ArrayList<>();
        for (RendezVous r : rdvs) {
            int voie = 0;
            while (voie < finDeVoie.size() && finDeVoie.get(voie).isAfter(r.getDateHeure().minusMinutes(1))) {
                voie++;
            }
            if (voie == finDeVoie.size()) {
                finDeVoie.add(r.getFin());
            } else {
                finDeVoie.set(voie, r.getFin());
            }
            voies.add(voie);
        }
        return voies;
    }

    private static Color couleur(StatutRdv s) {
        return switch (s) {
            case CONFIRME -> Theme.succes();
            case TERMINE -> new Color(0x6B7280);
            case ANNULE -> Theme.erreur();
            case ABSENT -> Theme.avertissement();
            default -> new Color(0x3B82F6);
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont().deriveFont(12f));
        FontMetrics fm = g2.getFontMetrics();
        int marge = 8;
        int largeur = getWidth() - 2 * marge;
        double pxParMinute = largeur / ((FIN - DEBUT) * 60.0);

        // axe des heures
        for (int h = DEBUT; h <= FIN; h++) {
            int x = marge + (int) ((h - DEBUT) * 60 * pxParMinute);
            g2.setColor(Theme.bordure());
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{2f, 4f}, 0f));
            g2.drawLine(x, 26, x, getHeight() - 4);
            g2.setColor(Theme.texteSecondaire());
            String e = String.format("%02d:00", h);
            g2.drawString(e, Math.min(Math.max(0, x - fm.stringWidth(e) / 2), getWidth() - fm.stringWidth(e)), 14);
        }
        g2.setStroke(new BasicStroke(1f));

        if (rdvs.isEmpty()) {
            g2.setColor(Theme.texteSecondaire());
            String m = "Aucun rendez-vous aujourd'hui";
            g2.drawString(m, (getWidth() - fm.stringWidth(m)) / 2, getHeight() / 2 + 10);
            g2.dispose();
            return;
        }
        List<Integer> voies = affecterVoies();
        for (int i = 0; i < rdvs.size(); i++) {
            RendezVous r = rdvs.get(i);
            LocalTime debut = r.getDateHeure().toLocalTime();
            int minutes = (debut.getHour() - DEBUT) * 60 + debut.getMinute();
            int x = marge + (int) (Math.max(0, minutes) * pxParMinute);
            String texte = r.getPatient().getNomComplet();
            int pw = Math.max((int) (r.getDureeMinutes() * pxParMinute), fm.stringWidth(texte) + 50);
            pw = Math.min(pw, getWidth() - x - 2);
            int y = 34 + voies.get(i) * HAUTEUR_VOIE;
            Color c = couleur(r.getStatut());
            g2.setColor(c);
            g2.fillRoundRect(x, y, pw, 34, 34, 34);
            g2.setColor(Color.WHITE);
            g2.fillOval(x + 7, y + 7, 20, 20);
            g2.setColor(c);
            String ini = texte.substring(0, 1).toUpperCase();
            g2.drawString(ini, x + 17 - fm.stringWidth(ini) / 2, y + 21);
            g2.setColor(Color.WHITE);
            g2.drawString(clip(texte, fm, pw - 40), x + 33, y + 21);
        }
        // trait « maintenant »
        LocalTime now = LocalTime.now();
        int m = (now.getHour() - DEBUT) * 60 + now.getMinute();
        if (m >= 0 && m <= (FIN - DEBUT) * 60) {
            int x = marge + (int) (m * pxParMinute);
            g2.setColor(Theme.accent());
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 3f}, 0f));
            g2.drawLine(x, 22, x, getHeight() - 4);
        }
        g2.dispose();
    }

    private static String clip(String s, FontMetrics fm, int largeur) {
        if (fm.stringWidth(s) <= largeur) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && fm.stringWidth(t + "…") > largeur) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }
}
