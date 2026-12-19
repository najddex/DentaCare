package com.dentacare.ui;

import com.dentacare.service.AuthService;

import javax.swing.JPasswordField;
import java.awt.Window;

/** Changement du mot de passe de l'utilisateur connecté (ancien mot de passe exigé). */
final class MotDePasseDialog extends FormDialog {

    private final AuthService auth;
    private final JPasswordField ancien = new JPasswordField();
    private final JPasswordField nouveau = new JPasswordField();
    private final JPasswordField confirmation = new JPasswordField();

    MotDePasseDialog(Window parent, AuthService auth) {
        super(parent, "Changer mon mot de passe", "Enregistrer");
        this.auth = auth;
        for (JPasswordField f : new JPasswordField[]{ancien, nouveau, confirmation}) {
            f.putClientProperty("JPasswordField.showRevealButton", true);
        }
        ajouter("MOT DE PASSE ACTUEL", ancien);
        ajouter("NOUVEAU MOT DE PASSE (" + AuthService.LONGUEUR_MIN_MOT_DE_PASSE + " CARACTÈRES MINIMUM)", nouveau);
        ajouter("CONFIRMATION", confirmation);
        construire(440);
    }

    @Override
    void soumettre() {
        String a = new String(ancien.getPassword());
        String n = new String(nouveau.getPassword());
        String c = new String(confirmation.getPassword());
        executer(() -> {
            auth.changerMonMotDePasse(a, n, c);
            return Boolean.TRUE;
        });
    }
}
