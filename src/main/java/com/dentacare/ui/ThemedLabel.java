package com.dentacare.ui;

import javax.swing.JLabel;
import javax.swing.UIManager;
import java.awt.Font;

/** Libellé dont la police et la couleur suivent la charte graphique, thème clair ou sombre. */
final class ThemedLabel extends JLabel {

    enum Style { CHIFFRE, NOTE, TITRE, SOUS_TITRE, SECTION, LIBELLE_CHAMP, SECONDAIRE, BARRE_NOM, BARRE_SECONDAIRE }

    private final Style style;

    ThemedLabel(String texte, Style style) {
        super(style == Style.LIBELLE_CHAMP ? casseNormale(texte) : texte);
        this.style = style;
        appliquer();
    }

    /** « NOUVEAU MOT DE PASSE » devient « Nouveau mot de passe » : les majuscules espacées fatiguent la lecture. */
    private static String casseNormale(String texte) {
        if (texte == null || texte.length() < 4 || !texte.equals(texte.toUpperCase(java.util.Locale.ROOT))) {
            return texte;
        }
        String bas = texte.toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(bas.charAt(0)) + bas.substring(1);
    }

    /** Appelée à chaque changement de thème : on réapplique la charte. */
    @Override
    public void updateUI() {
        super.updateUI();
        if (style != null) {
            appliquer();
        }
    }

    private void appliquer() {
        Font base = UIManager.getFont("Label.font");
        switch (style) {
            case CHIFFRE -> {
                setFont(Theme.semiGras(base, 30f));
                setForeground(Theme.texte());
            }
            case NOTE -> {
                setFont(base.deriveFont(Font.PLAIN, 12f));
                setForeground(Theme.texteSecondaire());
            }
            case TITRE -> {
                setFont(Theme.semiGras(base, 24f));
                setForeground(Theme.texte());
            }
            case SOUS_TITRE -> {
                setFont(base.deriveFont(Font.PLAIN, 14f));
                setForeground(Theme.texteSecondaire());
            }
            case SECTION -> {
                setFont(Theme.semiGras(base, 15f));
                setForeground(Theme.texte());
            }
            case LIBELLE_CHAMP -> {
                // libellé de champ ou de groupe : casse normale, graisse semi-grasse, pas de majuscules espacées
                setFont(Theme.semiGras(base, 12.5f));
                setForeground(Theme.texteSecondaire());
            }
            case SECONDAIRE -> {
                setFont(base.deriveFont(Font.PLAIN, 13f));
                setForeground(Theme.texteSecondaire());
            }
            case BARRE_NOM -> {
                setFont(Theme.semiGras(base, 14f));
                setForeground(Theme.texte());
            }
            case BARRE_SECONDAIRE -> {
                setFont(base.deriveFont(Font.PLAIN, 12f));
                setForeground(Theme.barreLateraleTexte());
            }
        }
    }
}
