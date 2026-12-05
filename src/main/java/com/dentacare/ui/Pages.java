package com.dentacare.ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.function.Function;

/** Briques d'interface communes aux écrans de modules (en-tête, tableau, boutons). */
final class Pages {

    private Pages() {
    }

    static JPanel entete(String titre, String sousTitre, JComponent actions) {
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        ThemedLabel t = new ThemedLabel(titre, ThemedLabel.Style.TITRE);
        ThemedLabel s = new ThemedLabel(sousTitre, ThemedLabel.Style.SOUS_TITRE);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        titres.add(t);
        titres.add(Box.createVerticalStrut(4));
        titres.add(s);
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titres, BorderLayout.WEST);
        if (actions != null) {
            JPanel droite = new JPanel(new BorderLayout());
            droite.setOpaque(false);
            droite.add(actions, BorderLayout.SOUTH);
            entete.add(droite, BorderLayout.EAST);
        }
        return entete;
    }

    /** Rangée de boutons alignés à droite. */
    static JPanel rangee(JComponent... composants) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        for (int i = 0; i < composants.length; i++) {
            if (i > 0) {
                p.add(Box.createHorizontalStrut(8));
            }
            p.add(composants[i]);
        }
        return p;
    }

    static JButton principal(String texte) {
        JButton b = new JButton(texte);
        b.setFont(b.getFont().deriveFont(Font.BOLD));
        b.putClientProperty("JButton.buttonType", "default");
        return b;
    }

    static DefaultTableModel modele(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    static JTable table(DefaultTableModel modele) {
        JTable t = new JTable(modele);
        t.setRowHeight(38);
        t.setShowVerticalLines(false);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.getTableHeader().setReorderingAllowed(false);
        return t;
    }

    /** Tableau dans une carte arrondie. */
    static CardPanel carte(JTable table) {
        JScrollPane defilement = new JScrollPane(table);
        defilement.setBorder(null);
        defilement.getViewport().setOpaque(false);
        CardPanel carte = new CardPanel(new BorderLayout(), 14);
        carte.setBorder(new EmptyBorder(8, 8, 8, 8));
        carte.add(defilement, BorderLayout.CENTER);
        return carte;
    }

    /** Colore (et met en gras) une colonne selon sa valeur texte. */
    static void colorer(JTable table, int colonne, Function<String, Color> couleur) {
        table.getColumnModel().getColumn(colonne).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valeur, boolean sel, boolean focus,
                                                            int ligne, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, valeur, sel, focus, ligne, col);
                l.setFont(l.getFont().deriveFont(Font.BOLD));
                if (!sel) {
                    Color c = couleur.apply(String.valueOf(valeur));
                    if (c != null) {
                        l.setForeground(c);
                    }
                }
                return l;
            }
        });
    }

    static void alignerADroite(JTable table, int colonne) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(colonne).setCellRenderer(r);
    }

    static void erreur(Component parent, Throwable t) {
        JOptionPane.showMessageDialog(parent, UiTask.message(t), "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    static boolean confirmer(Component parent, String message, String titre) {
        return JOptionPane.showConfirmDialog(parent, message, titre, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
