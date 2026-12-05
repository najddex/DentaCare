package com.dentacare.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.prefs.Preferences;

/**
 * Charte graphique : couleurs de marque, thèmes clair et sombre (voir le document « Charte graphique »).
 * Le thème choisi est mémorisé entre deux lancements.
 */
public final class Theme {

    // Couleurs de marque et d'état (identiques dans les deux thèmes)
    public static final Color BLEU_PROFOND = new Color(0x0B3C5D);
    public static final Color TURQUOISE = new Color(0x1CC5B7);
    public static final Color BLEU_GLACIER = new Color(0xE3F4F8);
    public static final Color SUCCES = new Color(0x2E9E6B);
    public static final Color AVERTISSEMENT = new Color(0xF2A93B);
    public static final Color ERREUR = new Color(0xD64545);

    private static final String PREF_SOMBRE = "theme.sombre";
    private static boolean sombre;

    private Theme() {
    }

    // ------------------------------------------------------------ couleurs dépendantes du thème

    public static Color fond() {
        return sombre ? new Color(0x0A1A24) : new Color(0xF5FAFC);
    }

    public static Color surface() {
        return sombre ? new Color(0x112634) : Color.WHITE;
    }

    public static Color texte() {
        return sombre ? new Color(0xE6F1F6) : new Color(0x14212B);
    }

    public static Color texteSecondaire() {
        return sombre ? new Color(0x8FAAB9) : new Color(0x5A6C7A);
    }

    public static Color bordure() {
        return sombre ? new Color(0x1E3948) : new Color(0xDCE8EE);
    }

    public static Color barreLaterale() {
        return sombre ? new Color(0x07121A) : BLEU_PROFOND;
    }

    public static Color barreLateraleTexte() {
        return sombre ? new Color(0x8FAAB9) : new Color(0xB9D3E0);
    }

    public static boolean isSombre() {
        return sombre;
    }

    // ------------------------------------------------------------ installation du thème

    /** À appeler une seule fois au démarrage, avant de créer la moindre fenêtre. */
    public static void installSaved() {
        sombre = lirePreference();
        appliquer();
    }

    /** Bascule entre thème clair et sombre et met à jour toutes les fenêtres ouvertes. */
    public static void setSombre(boolean valeur) {
        if (valeur == sombre) {
            return;
        }
        sombre = valeur;
        try {
            Preferences.userNodeForPackage(Theme.class).putBoolean(PREF_SOMBRE, valeur);
        } catch (RuntimeException ignored) {
            // la préférence n'est pas vitale
        }
        appliquer();
        FlatLaf.updateUI();
    }

    private static boolean lirePreference() {
        try {
            return Preferences.userNodeForPackage(Theme.class).getBoolean(PREF_SOMBRE, false);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static void appliquer() {
        Map<String, String> variables = new HashMap<>();
        variables.put("@accentColor", "#1CC5B7");
        variables.put("@background", sombre ? "#0A1A24" : "#F5FAFC");
        variables.put("@foreground", sombre ? "#E6F1F6" : "#14212B");
        FlatLaf.setGlobalExtraDefaults(variables);

        // Composants : coins arrondis (rayon 10 px), barres de défilement fines
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));

        // Tableaux : lignes zébrées, marges, survol/sélection turquoise discrets, pas de grille
        UIManager.put("Table.cellMargins", new Insets(4, 14, 4, 14));
        UIManager.put("Table.alternateRowColor", Color.decode(sombre ? "#0E202C" : "#EDF6F9"));
        UIManager.put("Table.selectionBackground", Color.decode(sombre ? "#136C69" : "#BFEFEA"));
        UIManager.put("Table.selectionInactiveBackground", Color.decode(sombre ? "#136C69" : "#BFEFEA"));
        UIManager.put("Table.selectionForeground", Color.decode(sombre ? "#FFFFFF" : "#0B3C5D"));
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 0));
        UIManager.put("TableHeader.height", 40);
        UIManager.put("TableHeader.background", Color.decode(sombre ? "#10242F" : "#E3F4F8"));
        UIManager.put("TableHeader.foreground", Color.decode(sombre ? "#9FB6C3" : "#4B6272"));
        UIManager.put("TableHeader.separatorColor", Color.decode(sombre ? "#10242F" : "#E3F4F8"));
        UIManager.put("TableHeader.bottomSeparatorColor", Color.decode(sombre ? "#1E3A49" : "#C9E3EA"));
        UIManager.put("TabbedPane.selectedBackground", Color.decode(sombre ? "#10242F" : "#E3F4F8"));
        UIManager.put("TabbedPane.underlineColor", TURQUOISE);
        UIManager.put("TabbedPane.tabHeight", 40);

        // Bouton principal : fond turquoise, texte bleu profond (charte § 6)
        UIManager.put("Button.default.background", TURQUOISE);
        UIManager.put("Button.default.foreground", BLEU_PROFOND);

        // Boîtes de dialogue en français
        UIManager.put("OptionPane.yesButtonText", "Oui");
        UIManager.put("OptionPane.noButtonText", "Non");
        UIManager.put("OptionPane.cancelButtonText", "Annuler");
        UIManager.put("OptionPane.okButtonText", "OK");

        String famille = choisirPolice("Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue");
        if (famille != null) {
            UIManager.put("defaultFont", new FontUIResource(famille, Font.PLAIN, 14));
        }

        if (sombre) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
    }

    private static String choisirPolice(String... candidates) {
        Set<String> disponibles = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String c : candidates) {
            if (disponibles.contains(c)) {
                return c;
            }
        }
        return null;
    }
}
