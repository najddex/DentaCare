package com.dentacare.ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.function.Function;

/** Briques d'interface communes aux écrans de modules (en-tête, tableau, boutons). */
final class Pages {

    /** Marge intérieure commune aux cellules et aux en-têtes : c'est elle qui aligne les colonnes. */
    private static final int MARGE_CELLULE = 16;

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

    /** Bouton d'action principale de l'écran (une seule par écran). */
    static JButton principal(String texte) {
        return new BoutonPrincipal(texte);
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
        return table(modele, "Aucun résultat");
    }

    /** Tableau avec message affiché au centre quand il est vide (état vide). */
    static JTable table(DefaultTableModel modele, String messageVide) {
        JTable t = new JTable(modele) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                            java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(Theme.texteSecondaire());
                    java.awt.FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(messageVide, Math.max(12, (getWidth() - fm.stringWidth(messageVide)) / 2), 56);
                    g2.dispose();
                }
            }
        };
        t.setRowHeight(48);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(Theme.bordure());
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        t.setDefaultRenderer(Object.class, new Cellule(SwingConstants.LEFT));

        JTableHeader entete = t.getTableHeader();
        entete.setReorderingAllowed(false);
        entete.setResizingAllowed(false);
        entete.setDefaultRenderer(new EnTete());
        return t;
    }

    /**
     * Répartit la largeur entre les colonnes selon des poids relatifs (ex. 1, 2, 2, 2, 2, 1).
     * Évite les colonnes toutes égales, où un numéro de dossier occupe autant de place qu'un nom.
     */
    static void largeurs(JTable table, int... poids) {
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        for (int i = 0; i < poids.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(poids[i] * 100);
        }
    }

    /** Tableau dans une carte arrondie. */
    static CardPanel carte(JTable table) {
        JScrollPane defilement = new JScrollPane(table);
        // Bordure vide explicite : avec setBorder(null), FlatLaf réinstalle sa propre bordure
        // à chaque mise à jour du thème, ce qui dessinait un deuxième cadre à l'intérieur de la carte.
        defilement.setBorder(BorderFactory.createEmptyBorder());
        defilement.setViewportBorder(BorderFactory.createEmptyBorder());
        defilement.getViewport().setOpaque(false);
        CardPanel carte = new CardPanel(new BorderLayout(), 14);
        carte.setBorder(new EmptyBorder(6, 6, 6, 6));
        carte.add(defilement, BorderLayout.CENTER);
        return carte;
    }

    /** Affiche une colonne sous forme de « pilule » colorée selon sa valeur texte (statuts). */
    static void colorer(JTable table, int colonne, Function<String, Color> couleur) {
        table.getColumnModel().getColumn(colonne).setCellRenderer(new TableCellRenderer() {
            private final Pilule pilule = new Pilule();

            @Override
            public Component getTableCellRendererComponent(JTable t, Object valeur, boolean sel, boolean focus,
                                                            int ligne, int col) {
                Color c = couleur.apply(String.valueOf(valeur));
                pilule.regler(String.valueOf(valeur), c != null ? c : Theme.texteSecondaire(),
                        sel ? t.getSelectionBackground() : t.getBackground());
                return pilule;
            }
        });
    }

    /** Étiquette de statut : fond = couleur très atténuée, texte = couleur, coins arrondis. */
    private static final class Pilule extends JPanel {
        private String texte = "";
        private Color couleur = Color.GRAY;

        Pilule() {
            setOpaque(true);
        }

        void regler(String texte, Color couleur, Color fond) {
            this.texte = texte;
            this.couleur = couleur;
            setBackground(fond);
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            super.paintComponent(g);
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.semiGras(getFont(), 12f));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(texte) + 20;
            int h = 24;
            int x = MARGE_CELLULE;
            int y = (getHeight() - h) / 2;
            g2.setColor(new Color(couleur.getRed(), couleur.getGreen(), couleur.getBlue(), 36));
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.setColor(couleur);
            g2.drawString(texte, x + 10, y + (h + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    /** Cellule standard : marge intérieure fixe (alignée sur l'en-tête), pas de cadre de focus. */
    private static final class Cellule extends DefaultTableCellRenderer {
        private final int alignement;

        Cellule(int alignement) {
            this.alignement = alignement;
        }

        int alignement() {
            return alignement;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object valeur, boolean sel, boolean focus,
                                                        int ligne, int col) {
            super.getTableCellRendererComponent(table, valeur, sel, false, ligne, col);
            setBorder(new EmptyBorder(0, MARGE_CELLULE, 0, MARGE_CELLULE));
            setHorizontalAlignment(alignement);
            return this;
        }
    }

    /** En-tête de colonne : texte secondaire discret, même marge et même alignement que les cellules. */
    private static final class EnTete extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object valeur, boolean sel, boolean focus,
                                                        int ligne, int col) {
            super.getTableCellRendererComponent(table, valeur, false, false, ligne, col);
            setFont(Theme.semiGras(table.getFont(), 12.5f));
            setForeground(Theme.texteSecondaire());
            setBackground(Theme.surface());
            setBorder(new EmptyBorder(0, MARGE_CELLULE, 0, MARGE_CELLULE));
            TableCellRenderer rendu = table.getColumnModel().getColumn(col).getCellRenderer();
            setHorizontalAlignment(rendu instanceof Cellule c ? c.alignement() : SwingConstants.LEFT);
            return this;
        }
    }

    static void alignerADroite(JTable table, int colonne) {
        table.getColumnModel().getColumn(colonne).setCellRenderer(new Cellule(SwingConstants.RIGHT));
    }

    static void erreur(Component parent, Throwable t) {
        JOptionPane.showMessageDialog(parent, UiTask.message(t), "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    static boolean confirmer(Component parent, String message, String titre) {
        return JOptionPane.showConfirmDialog(parent, message, titre, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
