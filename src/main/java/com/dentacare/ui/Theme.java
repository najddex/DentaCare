package com.dentacare.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Dimension;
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
 * Charte graphique : une palette neutre et sobre, un seul accent (vert sarcelle) utilisé avec parcimonie,
 * une seule famille de caractères (Inter) en deux graisses (normale et semi-grasse).
 * Le thème choisi est mémorisé entre deux lancements.
 */
public final class Theme {

    // Couleurs de marque et d'état (variantes du thème clair ; voir succes() etc. pour le thème sombre)
    public static final Color BLEU_PROFOND = new Color(0x0F2A33);
    /** Sarcelle de la marque (mot « Care » du logo). */
    public static final Color TURQUOISE = new Color(0x0F766E);
    /** Bleu marine de la charte : couleur d'action en thème clair. */
    public static final Color MARINE = new Color(0x0B2545);
    /** Bleu vif de la maquette de l'accueil (boutons, barres, cadre). */
    public static final Color BLEU_VIF = new Color(0x0A5CF5);
    public static final Color BLEU_CLAIR = new Color(0xB3CFFB);
    public static final Color VERT_PASTILLE = new Color(0xD5F26B);
    public static final Color BLEU_GLACIER = new Color(0xE8EFF8);
    public static final Color SUCCES = new Color(0x15803D);
    public static final Color AVERTISSEMENT = new Color(0xB45309);
    public static final Color ERREUR = new Color(0xBE123C);

    private static final String PREF_SOMBRE = "theme.sombre";
    private static boolean sombre;
    /** Mode « administrateur » : palette nuit bleutée (non mémorisée), active le temps d'une session d'administration. */
    private static boolean admin;

    /** Famille de la graisse « semi-grasse » ; null = on retombe sur le gras de la famille courante. */
    private static String familleSemiGras;

    private Theme() {
    }

    // ------------------------------------------------------------ couleurs dépendantes du thème

    public static Color fond() {
        return admin && sombre ? new Color(0x0A0E2A) : sombre ? new Color(0x0E1116) : new Color(0xEFEFEF);
    }

    /** Cadre extérieur (bleu vif de la maquette) autour de l'accueil. */
    public static Color cadre() {
        return fond();
    }

    public static Color surface() {
        return admin && sombre ? new Color(0x131A44) : sombre ? new Color(0x151A21) : Color.WHITE;
    }

    public static Color texte() {
        return admin && sombre ? new Color(0xF2F4FF) : sombre ? new Color(0xE7EAEE) : new Color(0x0F1F38);
    }

    public static Color texteSecondaire() {
        return admin && sombre ? new Color(0x8E97C9) : sombre ? new Color(0x8D97A5) : new Color(0x5A6B80);
    }

    public static Color bordure() {
        return admin && sombre ? new Color(0x232B63) : sombre ? new Color(0x252C36) : new Color(0xD9E2EC);
    }

    /** Couleur d'accentuation : bleu marine en thème clair, sarcelle adoucie en thème sombre. */
    public static Color accent() {
        return admin && sombre ? new Color(0x6C7BFF) : sombre ? new Color(0x5B9BFF) : BLEU_VIF;
    }

    /** Fond du bouton secondaire « doux » (ex. Annuler) : sarcelle très pâle. */
    public static Color accentPale() {
        return sombre ? new Color(0x1C2E32) : new Color(0xDDF4F1);
    }

    /** Bandeau de navigation du haut (accueil administrateur). */
    public static Color bandeau() {
        return sombre ? new Color(0x111826) : new Color(0x0B2545);
    }

    /** Fond doux de l'accent : élément de menu actif, ligne sélectionnée. */
    public static Color accentDoux() {
        return admin && sombre ? new Color(0x222B66) : sombre ? new Color(0x1B2A44) : new Color(0xDDE9FF);
    }

    /** Couleur du texte posé sur un fond d'accent (bouton principal, pastille). */
    public static Color surAccent() {
        return admin && sombre ? Color.WHITE : sombre ? new Color(0x06142E) : Color.WHITE;
    }

    public static Color succes() {
        return sombre ? new Color(0x5FC98A) : SUCCES;
    }

    public static Color avertissement() {
        return sombre ? new Color(0xE0A94A) : AVERTISSEMENT;
    }

    public static Color erreur() {
        return sombre ? new Color(0xF0708F) : ERREUR;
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

    // ------------------------------------------------------------ typographie

    /** Version semi-grasse (graisse 600) de la police de base, à la taille demandée. */
    public static Font semiGras(Font base, float taille) {
        if (familleSemiGras != null) {
            return new Font(familleSemiGras, Font.PLAIN, 1).deriveFont(taille);
        }
        return base.deriveFont(Font.BOLD, taille);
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

    public static boolean isAdmin() {
        return admin;
    }

    /** Passe en palette administrateur sans toucher à la préférence enregistrée. */
    public static void entrerModeAdmin() {
        if (admin) {
            return;
        }
        admin = true;
        appliquer();
        FlatLaf.updateUI();
    }

    /** Revient à la palette choisie par l'utilisateur (appelé à l'écran de connexion). */
    public static void quitterModeAdmin() {
        if (!admin) {
            return;
        }
        admin = false;
        sombre = lirePreference();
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
        variables.put("@accentColor", hex(accent()));
        variables.put("@background", hex(fond()));
        variables.put("@foreground", hex(texte()));
        FlatLaf.setGlobalExtraDefaults(variables);

        String famille = installerPolice();
        if (famille != null) {
            UIManager.put("defaultFont", new FontUIResource(famille, Font.PLAIN, 14));
        }

        if (sombre) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }

        // Les réglages ci-dessous sont posés APRÈS l'installation du look and feel : c'est la seule
        // façon de garantir qu'ils ne sont pas écrasés par les valeurs par défaut de FlatLaf.
        reglerComposants();
        reglerTableaux();
        reglerBoutons();
    }

    private static void reglerComposants() {
        // Rayons modestes (8 px) : sobre, sans effet « pastille de jeu »
        UIManager.put("Button.arc", 8);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("CheckBox.arc", 4);
        // Focus discret : une bordure d'accent de 1 px, pas de halo épais
        UIManager.put("Component.focusWidth", 0);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.focusedBorderColor", accent());
        UIManager.put("Component.borderColor", bordure());
        UIManager.put("TextField.background", surface());
        UIManager.put("PasswordField.background", surface());
        UIManager.put("ComboBox.background", surface());
        UIManager.put("Panel.background", fond());
        UIManager.put("Separator.foreground", bordure());
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("TabbedPane.selectedBackground", surface());
        UIManager.put("TabbedPane.underlineColor", accent());
        UIManager.put("TabbedPane.tabHeight", 40);

        // Boîtes de dialogue en français
        UIManager.put("OptionPane.yesButtonText", "Oui");
        UIManager.put("OptionPane.noButtonText", "Non");
        UIManager.put("OptionPane.cancelButtonText", "Annuler");
        UIManager.put("OptionPane.okButtonText", "OK");
    }

    private static void reglerBoutons() {
        UIManager.put("Button.background", surface());
        UIManager.put("Button.foreground", texte());
        UIManager.put("Button.borderColor", bordure());
        UIManager.put("Button.hoverBackground", sombre ? new Color(0x1B212A) : new Color(0xF3F4F6));
        UIManager.put("Button.pressedBackground", sombre ? new Color(0x222A35) : new Color(0xE9EBEF));
        UIManager.put("Button.disabledBorderColor", bordure());
        // Bouton par défaut d'une fenêtre (touche Entrée) : accent plein
        UIManager.put("Button.default.background", accent());
        UIManager.put("Button.default.foreground", surAccent());
        UIManager.put("Button.default.borderColor", accent());
        UIManager.put("Button.default.hoverBackground", sombre ? new Color(0x7DB0FF) : new Color(0x0849C4));
        UIManager.put("Button.default.pressedBackground", sombre ? new Color(0x4A86E8) : new Color(0x063A9E));
    }

    private static void reglerTableaux() {
        Color selection = accentDoux();
        UIManager.put("Table.background", surface());
        UIManager.put("Table.foreground", texte());
        UIManager.put("Table.cellMargins", new Insets(0, 16, 0, 16));
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.gridColor", bordure());
        UIManager.put("Table.selectionBackground", selection);
        UIManager.put("Table.selectionInactiveBackground", selection);
        UIManager.put("Table.selectionForeground", texte());
        UIManager.put("Table.selectionInactiveForeground", texte());
        UIManager.put("TableHeader.height", 40);
        UIManager.put("TableHeader.background", surface());
        UIManager.put("TableHeader.foreground", texteSecondaire());
        UIManager.put("TableHeader.separatorColor", surface());
        UIManager.put("TableHeader.bottomSeparatorColor", bordure());
    }

    /**
     * Installe Inter si elle est disponible ; à défaut, la première police système convenable.
     * Retourne le nom de la famille de base, ou null si on garde celle de FlatLaf.
     */
    private static String installerPolice() {
        try {
            // Inter est optionnelle : si le jar « flatlaf-fonts-inter » est présent dans le projet, on l'utilise ;
            // sinon on passe à la police système, sans aucune erreur de compilation.
            Class<?> inter = Class.forName("com.formdev.flatlaf.fonts.inter.FlatInterFont");
            inter.getMethod("install").invoke(null);
            String famille = (String) inter.getField("FAMILY").get(null);
            String legere = (String) inter.getField("FAMILY_LIGHT").get(null);
            String semi = (String) inter.getField("FAMILY_SEMIBOLD").get(null);
            FlatLaf.setPreferredFontFamily(famille);
            FlatLaf.setPreferredLightFontFamily(legere);
            FlatLaf.setPreferredSemiboldFontFamily(semi);
            familleSemiGras = semi;
            return famille;
        } catch (ReflectiveOperationException | LinkageError indisponible) {
            familleSemiGras = null;
            String systeme = choisirPolice("Segoe UI", "SF Pro Text", "Helvetica Neue", "Inter");
            if ("Segoe UI".equals(systeme) && choisirPolice("Segoe UI Semibold") != null) {
                familleSemiGras = "Segoe UI Semibold";
            }
            return systeme;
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

    private static String hex(Color c) {
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }
}
