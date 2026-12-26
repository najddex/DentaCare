package com.dentacare.ui;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Bouton dessiné par l'application : « principal » (fond d'accent plein) ou « doux » (fond pâle,
 * pour l'action secondaire, ex. Annuler). Il est peint ici plutôt que configuré par une propriété
 * FlatLaf, pour que l'action principale d'un écran soit toujours identifiable au premier regard.
 * L'anneau de focus n'apparaît qu'à la navigation au clavier.
 */
final class BoutonPrincipal extends JButton {

    private final boolean doux;
    private boolean sourisEnfoncee;
    private boolean focusClavier;

    BoutonPrincipal(String texte) {
        this(texte, false);
    }

    private BoutonPrincipal(String texte, boolean doux) {
        super(texte);
        this.doux = doux;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setRolloverEnabled(true);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                sourisEnfoncee = true;
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                focusClavier = !sourisEnfoncee;
                sourisEnfoncee = false;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                focusClavier = false;
                repaint();
            }
        });
        appliquer();
    }

    /** Variante secondaire : fond sarcelle pâle, texte de la couleur d'accent. */
    static BoutonPrincipal doux(String texte) {
        return new BoutonPrincipal(texte, true);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        appliquer();
    }

    private void appliquer() {
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setBorder(new EmptyBorder(9, 18, 9, 18));
        setForeground(doux ? (Theme.isSombre() ? Theme.texte() : Theme.MARINE) : Theme.surAccent());
        setFont(Theme.semiGras(getFont(), 14f));
    }

    private static Color melange(Color a, Color b, double part) {
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * part),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * part),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * part));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fond = doux ? Theme.accentPale() : Theme.accent();
        if (!isEnabled()) {
            fond = new Color(fond.getRed(), fond.getGreen(), fond.getBlue(), 90);
        } else if (getModel().isPressed()) {
            fond = melange(fond, Color.BLACK, 0.14);
        } else if (getModel().isRollover()) {
            fond = doux ? melange(fond, Theme.isSombre() ? Color.WHITE : Theme.MARINE, 0.07)
                    : melange(fond, Color.WHITE, 0.14);
        }
        g2.setColor(fond);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
        if (doux) {
            g2.setColor(melange(fond, Theme.isSombre() ? Color.WHITE : Theme.TURQUOISE, 0.22));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        }
        if (focusClavier && isFocusOwner()) {
            g2.setColor(Theme.texte());
            g2.setStroke(new java.awt.BasicStroke(1.5f));
            g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 12, 12);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
