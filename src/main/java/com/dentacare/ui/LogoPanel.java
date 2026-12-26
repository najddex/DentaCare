package com.dentacare.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/**
 * Logo DentaCare : icône + mot-symbole « Denta » (bleu profond, ou blanc sur fond sombre) et
 * « Care » (turquoise), avec la signature « Gestion de cabinet dentaire » (charte § 2).
 */
final class LogoPanel extends JPanel {

    private final JLabel nom = new JLabel();
    private final JLabel signature = new JLabel("GESTION DE CABINET DENTAIRE");
    private final boolean surFondSombre;
    private final float taillePolice;
    private final boolean avecSignature;

    LogoPanel(int hauteurIcone, boolean surFondSombre, boolean avecSignature) {
        this.surFondSombre = surFondSombre;
        this.avecSignature = avecSignature;
        this.taillePolice = hauteurIcone * 0.62f;

        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));

        JLabel icone = new JLabel(Ui.iconeApplication(hauteurIcone));
        add(icone);
        add(Box.createHorizontalStrut(Math.max(8, hauteurIcone / 4)));

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        nom.setAlignmentX(LEFT_ALIGNMENT);
        textes.add(nom);
        if (avecSignature) {
            signature.setAlignmentX(LEFT_ALIGNMENT);
            signature.setBorder(BorderFactory.createEmptyBorder(1, 2, 0, 0));
            textes.add(signature);
        }
        add(textes);
        appliquerStyle();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (nom != null) {
            appliquerStyle();
        }
    }

    private void appliquerStyle() {
        Font base = UIManager.getFont("Label.font");
        Color denta = surFondSombre || Theme.isSombre() ? Color.WHITE : Theme.BLEU_PROFOND;
        nom.setFont(base.deriveFont(Font.BOLD, taillePolice));
        Color care = surFondSombre || Theme.isSombre() ? new Color(0x4DB6A6) : Theme.TURQUOISE;
        nom.setText("<html><span style='color:" + hex(denta) + "'>Denta</span>"
                + "<span style='color:" + hex(care) + "'>Care</span></html>");
        if (avecSignature) {
            signature.setFont(base.deriveFont(Font.PLAIN, Math.max(8f, taillePolice * 0.32f)));
            signature.setForeground(surFondSombre ? Theme.barreLateraleTexte() : Theme.texteSecondaire());
        }
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }
}
