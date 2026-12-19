package com.dentacare.ui;

import com.dentacare.service.AuthService;

import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Window;

/** « Mot de passe oublié ? » : identifiant + code de secours (usage unique) + nouveau mot de passe. */
final class RecuperationDialog extends FormDialog {

    private final AuthService auth;
    private final JTextField login = new JTextField();
    private final JTextField code = new JTextField();
    private final JPasswordField nouveau = new JPasswordField();
    private final JPasswordField confirmation = new JPasswordField();

    RecuperationDialog(Window parent, AuthService auth, String loginSuggere) {
        super(parent, "Mot de passe oublié", "Réinitialiser");
        this.auth = auth;
        login.setText(loginSuggere == null ? "" : loginSuggere);
        code.putClientProperty("JTextField.placeholderText", "XXXX-XXXX-XXXX");
        nouveau.putClientProperty("JPasswordField.showRevealButton", true);
        confirmation.putClientProperty("JPasswordField.showRevealButton", true);
        ajouter("IDENTIFIANT", login);
        ajouter("CODE DE SECOURS", code);
        ajouter("NOUVEAU MOT DE PASSE (" + AuthService.LONGUEUR_MIN_MOT_DE_PASSE + " CARACTÈRES MINIMUM)", nouveau);
        ajouter("CONFIRMATION", confirmation);
        construire(460);
    }

    @Override
    void soumettre() {
        String l = login.getText();
        String c = code.getText();
        String n = new String(nouveau.getPassword());
        String cf = new String(confirmation.getPassword());
        executer(() -> {
            auth.reinitialiserAvecCode(l, c, n, cf);
            return Boolean.TRUE;
        });
    }
}
