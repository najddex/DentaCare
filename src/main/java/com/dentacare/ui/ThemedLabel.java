package com.dentacare.ui;

import javax.swing.JLabel;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.font.TextAttribute;
import java.util.HashMap;
import java.util.Map;

/** Libellé dont la police et la couleur suivent la charte graphique, thème clair ou sombre. */
final class ThemedLabel extends JLabel {

    enum Style { CHIFFRE, NOTE, TITRE, SOUS_TITRE, SECTION, LIBELLE_CHAMP, SECONDAIRE, BARRE_NOM, BARRE_SECONDAIRE }

    private final Style style;

    ThemedLabel(String texte, Style style) {
        super(texte);
        this.style = style;
        appliquer();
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
                setFont(base.deriveFont(Font.BOLD, 32f));
                setForeground(Theme.texte());
            }
            case NOTE -> {
                setFont(base.deriveFont(Font.PLAIN, 12f));
                setForeground(Theme.texteSecondaire());
            }
            case TITRE -> {
                setFont(base.deriveFont(Font.BOLD, 26f));
                setForeground(Theme.texte());
            }
            case SOUS_TITRE -> {
                setFont(base.deriveFont(Font.PLAIN, 14f));
                setForeground(Theme.texteSecondaire());
            }
            case SECTION -> {
                setFont(base.deriveFont(Font.BOLD, 16f));
                setForeground(Theme.texte());
            }
            case LIBELLE_CHAMP -> {
                Map<TextAttribute, Object> attributs = new HashMap<>();
                attributs.put(TextAttribute.TRACKING, 0.05f);
                setFont(base.deriveFont(Font.BOLD, 11f).deriveFont(attributs));
                setForeground(Theme.texteSecondaire());
            }
            case SECONDAIRE -> {
                setFont(base.deriveFont(Font.PLAIN, 13f));
                setForeground(Theme.texteSecondaire());
            }
            case BARRE_NOM -> {
                setFont(base.deriveFont(Font.BOLD, 14f));
                setForeground(Theme.texte());
            }
            case BARRE_SECONDAIRE -> {
                setFont(base.deriveFont(Font.PLAIN, 12f));
                setForeground(Theme.barreLateraleTexte());
            }
        }
    }
}
