package com.dentacare;

import com.dentacare.ui.LoginFrame;
import com.dentacare.ui.Theme;

import javax.swing.SwingUtilities;

/** Point d'entrée de DentaCare : applique le thème enregistré puis affiche l'écran de connexion. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        Theme.installSaved();
        SwingUtilities.invokeLater(() -> new LoginFrame(AppContext.get()).setVisible(true));
    }
}
