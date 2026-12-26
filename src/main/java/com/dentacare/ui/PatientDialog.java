package com.dentacare.ui;

import com.dentacare.model.Patient;
import com.dentacare.service.PatientService;

import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.Window;

/** Création ou modification d'un patient (PAT-1, PAT-2). */
final class PatientDialog extends FormDialog {

    private final PatientService service;
    private final Patient existant;
    private final JTextField nom = new JTextField();
    private final JTextField prenom = new JTextField();
    private final JTextField naissance = new JTextField();
    private final JTextField telephone = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField adresse = new JTextField();
    private final JTextArea antecedents = new JTextArea(3, 20);

    PatientDialog(Window parent, PatientService service, Patient existant) {
        super(parent, existant == null ? "Nouveau patient" : "Modifier le patient", existant == null ? "Créer le dossier" : "Enregistrer");
        this.service = service;
        this.existant = existant;
        naissance.putClientProperty("JTextField.placeholderText", "ex. 14/03/1992");
        telephone.putClientProperty("JTextField.placeholderText", "ex. 0661234567");
        email.putClientProperty("JTextField.placeholderText", "facultatif");
        ajouter("Nom", nom);
        ajouter("Prénom", prenom);
        ajouter("Date de naissance (JJ/MM/AAAA)", naissance);
        ajouter("Téléphone", telephone);
        ajouter("E-mail", email);
        ajouter("Adresse", adresse);
        antecedents.setLineWrap(true);
        antecedents.setWrapStyleWord(true);
        JScrollPane defilement = new JScrollPane(antecedents);
        defilement.setPreferredSize(new Dimension(300, 80));
        ajouter("Antécédents / allergies", defilement);
        if (existant != null) {
            nom.setText(existant.getNom());
            prenom.setText(existant.getPrenom());
            naissance.setText(Formats.date(existant.getDateNaissance()));
            telephone.setText(existant.getTelephone());
            email.setText(existant.getEmail());
            adresse.setText(existant.getAdresse());
            antecedents.setText(existant.getAntecedents());
        }
        construire(460);
    }

    @Override
    void soumettre() {
        Patient p = new Patient();
        p.setNom(nom.getText());
        p.setPrenom(prenom.getText());
        p.setDateNaissance(Formats.lireDate(naissance.getText(), "La date de naissance"));
        p.setTelephone(telephone.getText());
        p.setEmail(email.getText());
        p.setAdresse(adresse.getText());
        p.setAntecedents(antecedents.getText());
        if (existant == null) {
            executer(() -> service.creer(p));
        } else {
            p.setId(existant.getId());
            executer(() -> service.modifier(p));
        }
    }

    boolean isEnregistre() {
        return isValide();
    }
}
