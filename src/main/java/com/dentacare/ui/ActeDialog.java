package com.dentacare.ui;

import com.dentacare.model.Acte;
import com.dentacare.service.FinanceService;

import javax.swing.JTextField;
import java.awt.Window;
import java.math.BigDecimal;

/** Création ou modification d'un acte du catalogue (FIN-1, administrateur). */
final class ActeDialog extends FormDialog {

    private final FinanceService service;
    private final Acte existant;
    private final JTextField libelle = new JTextField();
    private final JTextField prix = new JTextField();

    ActeDialog(Window parent, FinanceService service, Acte existant) {
        super(parent, existant == null ? "Nouvel acte" : "Modifier l'acte", existant == null ? "Ajouter" : "Enregistrer");
        this.service = service;
        this.existant = existant;
        ajouter("LIBELLÉ", libelle);
        ajouter("PRIX (MAD)", prix);
        if (existant != null) {
            libelle.setText(existant.getLibelle());
            prix.setText(existant.getPrix().toPlainString());
        }
        construire(420);
    }

    @Override
    void soumettre() {
        String l = libelle.getText();
        BigDecimal p = Formats.lireMontant(prix.getText(), "Le prix");
        if (existant == null) {
            executer(() -> service.creerActe(l, p));
        } else {
            executer(() -> {
                service.modifierActe(existant.getId(), l, p);
                return Boolean.TRUE;
            });
        }
    }

    boolean isEnregistre() {
        return isValide();
    }
}
