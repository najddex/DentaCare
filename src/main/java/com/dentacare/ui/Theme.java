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
    public static final Color BLEU_PROFOND = new Color(0x052E3F);
    /** Bleu d'accent (boutons, éléments actifs, graphiques). Le nom historique est conservé. */
    public static final Color TURQUOISE = new Color(0x0E9F83);
    public static final Color BLEU_GLACIER = new Color(0xE4F6F1);
    public static final Color SUCCES = new Color(0x16A34A);
    public static final Color AVERTISSEMENT = new Color(0xF59E0B);
    public static final Color ERREUR = new Color(0xE11D48);

    private static final String PREF_SOMBRE = "theme.sombre";
    private static boolean sombre;

    private Theme() {
    }

    // ------------------------------------------------------------ couleurs dépendantes du thème

    public static Color fond() {
        return sombre ? new Color(0x0B1220) : new Color(0xF1F2F5);
    }

    public static Color surface() {
        return sombre ? new Color(0x131C2E) : Color.WHITE;
    }

    public static Color texte() {
        return sombre ? new Color(0xE8EDF6) : new Color(0x111827);
    }

    public static Color texteSecondaire() {
        return sombre ? new Color(0x93A1B8) : new Color(0x6B7280);
    }

    public static Color bordure() {
        return sombre ? new Color(0x222E47) : new Color(0xE5E7EB);
    }

    /** Couleur d'accentuation (bleu), un peu plus claire en thème sombre. */
    public static Color accent() {
        return sombre ? new Color(0x2DD4B0) : TURQUOISE;
    }

    /** Fond doux de l'accent : élément de menu actif, pastilles. */
    public static Color accentDoux() {
        return sombre ? new Color(0x12332F) : BLEU_GLACIER;
    }

    public static Color barreLaterale() {
        return surface();
    }

    public static Color barreLateraleTexte() {
        return texteSecondaire();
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
        variables.put("@accentColor", sombre ? "#2DD4B0" : "#0E9F83");
        variables.put("@background", sombre ? "#0B1220" : "#F1F2F5");
        variables.put("@foreground", sombre ? "#E8EDF6" : "#111827");
        FlatLaf.setGlobalExtraDefaults(variables);

        // Composants : coins arrondis (rayon 10 px), barres de défilement fines
        UIManager.put("Button.arc", 999);
        UIManager.put("Component.arc", 14);
        UIManager.put("TextComponent.arc", 14);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));

        // Tableaux : lignes zébrées, marges, sélection bleutée, pas de grille
        UIManager.put("Table.cellMargins", new Insets(4, 14, 4, 14));
        UIManager.put("Table.background", surface());
        UIManager.put("Table.alternateRowColor", Color.decode(sombre ? "#16213A" : "#F8F9FB"));
        UIManager.put("Table.selectionBackground", Color.decode(sombre ? "#14423C" : "#D5F1E9"));
        UIManager.put("Table.selectionInactiveBackground", Color.decode(sombre ? "#14423C" : "#D5F1E9"));
        UIManager.put("Table.selectionForeground", Color.decode(sombre ? "#FFFFFF" : "#064E3B"));
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 0));
        UIManager.put("TableHeader.height", 40);
        UIManager.put("TableHeader.background", Color.decode(sombre ? "#1A2540" : "#F3F4F6"));
        UIManager.put("TableHeader.foreground", Color.decode(sombre ? "#93A1B8" : "#6B7280"));
        UIManager.put("TableHeader.separatorColor", Color.decode(sombre ? "#1A2540" : "#F3F4F6"));
        UIManager.put("TableHeader.bottomSeparatorColor", Color.decode(sombre ? "#222E47" : "#E5E7EB"));
        UIManager.put("TabbedPane.selectedBackground", surface());
        UIManager.put("TabbedPane.underlineColor", accent());
        UIManager.put("TabbedPane.tabHeight", 40);

        // Bouton principal : fond turquoise, texte bleu profond (charte § 6)
        UIManager.put("Button.default.background", accent());
        UIManager.put("Button.default.foreground", Color.WHITE);
        UIManager.put("Button.background", surface());
        UIManager.put("Button.borderColor", bordure());
        UIManager.put("TextField.background", surface());
        UIManager.put("ComboBox.background", surface());
        UIManager.put("Panel.background", fond());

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
