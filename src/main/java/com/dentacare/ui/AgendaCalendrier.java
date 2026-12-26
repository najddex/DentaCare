package com.dentacare.ui;

import com.dentacare.model.RendezVous;
import com.dentacare.model.StatutRdv;

import javax.swing.JComponent;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Agenda en grille (jour ou semaine) : un bloc coloré par rendez-vous, selon le type de soin. */
final class AgendaCalendrier extends JComponent {

    private static final String[] SOINS = {"Détartrage", "Extraction", "Dévitalisation", "Carie", "Orthodontie", "Consultation"};
    private static final String[] MOTS = {"tartr|tartag|nettoy", "extract", "canal|vital|endo", "carie|obtur|plombage",
            "ortho|appareil", ""};
    private static final Color[] TEINTES = {new Color(0x2EC4B6), new Color(0xF0616D), new Color(0xF2B33D),
            new Color(0x56C271), new Color(0xA681F5), new Color(0x4C9BFF)};
    private static final int GAUCHE = 58;
    private static final int ENTETE = 54;

    private final List<Rectangle> zones = new ArrayList<>();
    private List<RendezVous> donnees = List.of();
    private LocalDate debut = LocalDate.now();
    private int jours = 6;
    private int choisi = -1;

    AgendaCalendrier(IntConsumer selection) {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                for (int i = 0; i < zones.size(); i++) {
                    if (zones.get(i).contains(e.getPoint())) {
                        choisi = i;
                        selection.accept(i);
                        repaint();
                    }
                }
            }
        });
    }

    void montrer(List<RendezVous> liste, LocalDate premierJour, int nombreJours) {
        donnees = liste;
        debut = premierJour;
        jours = nombreJours;
        choisi = -1;
        repaint();
    }

    private static int type(String motif) {
        String m = motif == null ? "" : motif.toLowerCase(Locale.FRENCH);
        for (int i = 0; i < MOTS.length - 1; i++) {
            for (String mot : MOTS[i].split("\\|")) {
                if (m.contains(mot)) {
                    return i;
                }
            }
        }
        return MOTS.length - 1;
    }

    private static int minutes(LocalTime t) {
        return (t.getHour() - 8) * 60 + t.getMinute();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Widgets.g2(g);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Font base = Widgets.police(12f);
        Font gras = Widgets.gras(12f);
        g2.setColor(Theme.surface());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
        double colonne = (getWidth() - GAUCHE - 12) / (double) jours;
        double heure = (getHeight() - ENTETE - 36) / 9.0;
        for (int h = 0; h <= 9; h++) {
            int y = (int) (ENTETE + h * heure);
            g2.setColor(Theme.bordure());
            g2.drawLine(GAUCHE, y, getWidth() - 12, y);
            g2.setColor(Theme.texteSecondaire());
            g2.setFont(base);
            g2.drawString(String.format("%02d:00", 8 + h), 14, y + 4);
        }
        for (int j = 0; j < jours; j++) {
            LocalDate d = debut.plusDays(j);
            int x = (int) (GAUCHE + j * colonne);
            boolean aujourdhui = d.equals(LocalDate.now());
            g2.setColor(Theme.bordure());
            g2.drawLine(x, ENTETE, x, (int) (ENTETE + 9 * heure));
            if (aujourdhui) {
                g2.setColor(Theme.accent());
                g2.fillRoundRect((int) (x + colonne / 2) - 46, 8, 92, 36, 12, 12);
            }
            String texte = d.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH));
            g2.setFont(gras);
            g2.setColor(aujourdhui ? Theme.surAccent() : Theme.texte());
            g2.drawString(texte, (int) (x + (colonne - g2.getFontMetrics().stringWidth(texte)) / 2), 31);
        }
        zones.clear();
        for (int i = 0; i < donnees.size(); i++) {
            RendezVous r = donnees.get(i);
            int j = (int) (r.getDateHeure().toLocalDate().toEpochDay() - debut.toEpochDay());
            int rang = 0;
            int total = 0;
            for (int k = 0; k < donnees.size(); k++) {
                if (donnees.get(k).getDateHeure().isBefore(r.getFin())
                        && donnees.get(k).getFin().isAfter(r.getDateHeure())) {
                    total++;
                    rang += k < i ? 1 : 0;
                }
            }
            double large = (colonne - 8) / Math.max(1, total);
            Rectangle z = new Rectangle((int) (GAUCHE + j * colonne + 4 + rang * large),
                    (int) (ENTETE + minutes(r.getDateHeure().toLocalTime()) * heure / 60) + 1,
                    (int) large - 3, Math.max(20, (int) (r.getDureeMinutes() * heure / 60) - 2));
            zones.add(z);
            boolean inactif = r.getStatut() == StatutRdv.ANNULE || r.getStatut() == StatutRdv.ABSENT;
            Color c = inactif ? Theme.texteSecondaire() : TEINTES[type(r.getMotif())];
            Graphics2D b = (Graphics2D) g2.create();
            b.setColor(Widgets.alpha(c, i == choisi ? 110 : 48));
            b.fillRoundRect(z.x, z.y, z.width, z.height, 12, 12);
            b.clipRect(z.x, z.y, z.width - 4, z.height);
            b.setColor(c);
            b.fillRoundRect(z.x, z.y, 5, z.height, 5, 5);
            b.setFont(gras);
            b.setColor(Theme.texte());
            b.drawString(Formats.heure(r.getDateHeure()) + "  " + r.getPatient().getNomComplet(), z.x + 11, z.y + 15);
            b.setFont(base);
            b.drawString(r.getMotif() == null ? "" : r.getMotif(), z.x + 11, z.y + 31);
            b.drawString(r.getStatut().getLibelle(), z.x + 11, z.y + 47);
            b.dispose();
            if (i == choisi) {
                g2.setColor(c);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(z.x, z.y, z.width, z.height, 12, 12);
                g2.setStroke(new BasicStroke(1f));
            }
        }
        g2.setFont(base);
        int x = GAUCHE;
        for (int i = 0; i < SOINS.length; i++) {
            g2.setColor(TEINTES[i]);
            g2.fillOval(x, getHeight() - 22, 10, 10);
            g2.setColor(Theme.texteSecondaire());
            g2.drawString(SOINS[i], x + 16, getHeight() - 13);
            x += 42 + g2.getFontMetrics().stringWidth(SOINS[i]);
        }
        g2.dispose();
    }
}
