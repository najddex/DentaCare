package com.dentacare.ui;

import com.dentacare.exception.DentaCareException;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Base des fenêtres de saisie : champs empilés (libellé + composant), zone d'erreur, boutons
 * Annuler / validation. Les erreurs de validation s'affichent dans la fenêtre, sans la fermer.
 */
abstract class FormDialog extends JDialog {

    private final JPanel formulaire = new FondPanel(new GridBagLayout());
    private final GridBagConstraints g = new GridBagConstraints();
    private final AlertPanel alerte = new AlertPanel(340);
    private final JButton boutonOk;
    private int ligne;
    private boolean valide;

    FormDialog(Window parent, String titre, String libelleOk) {
        super(parent, titre, ModalityType.APPLICATION_MODAL);
        boutonOk = new JButton(libelleOk);
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        formulaire.setBorder(new EmptyBorder(24, 28, 12, 28));
    }

    /** Ajoute un champ avec son libellé (majuscules, charte). */
    final void ajouter(String libelle, Component composant) {
        g.gridy = ligne++;
        g.insets = new Insets(ligne == 1 ? 0 : 14, 0, 0, 0);
        formulaire.add(new ThemedLabel(libelle, ThemedLabel.Style.LIBELLE_CHAMP), g);
        g.gridy = ligne++;
        g.insets = new Insets(6, 0, 0, 0);
        if (composant.getPreferredSize().height < 38) {
            composant.setPreferredSize(new Dimension(composant.getPreferredSize().width, 38));
        }
        formulaire.add(composant, g);
    }

    /** À appeler une fois tous les champs ajoutés. */
    final void construire(int largeurMin) {
        g.gridy = ligne++;
        g.insets = new Insets(14, 0, 0, 0);
        formulaire.add(alerte, g);

        JButton annuler = new JButton("Annuler");
        annuler.addActionListener(e -> dispose());
        boutonOk.setFont(boutonOk.getFont().deriveFont(Font.BOLD));
        boutonOk.putClientProperty("JButton.buttonType", "default");
        boutonOk.addActionListener(e -> {
            alerte.masquer();
            try {
                soumettre();
            } catch (DentaCareException ex) {
                echec(ex);
            }
        });
        JPanel boutons = new FondPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setBorder(new EmptyBorder(8, 28, 20, 28));
        boutons.add(annuler);
        boutons.add(boutonOk);

        setLayout(new BorderLayout());
        add(formulaire, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(boutonOk);
        setMinimumSize(new Dimension(largeurMin, 0));
        pack();
        setLocationRelativeTo(getOwner());
    }

    /** Lit les champs (peut lever ValidationException) puis appelle {@link #executer}. */
    abstract void soumettre();

    /** Exécute le travail hors du thread d'interface ; ferme la fenêtre en cas de succès. */
    final <T> void executer(Callable<T> travail) {
        executer(travail, r -> {
        });
    }

    final <T> void executer(Callable<T> travail, Consumer<T> apres) {
        boutonOk.setEnabled(false);
        UiTask.executer(travail, resultat -> {
            valide = true;
            apres.accept(resultat);
            dispose();
        }, this::echec);
    }

    final void echec(Throwable t) {
        boutonOk.setEnabled(true);
        alerte.afficher(UiTask.message(t));
        pack();
    }

    /** Vrai si l'enregistrement a réussi. */
    final boolean isValide() {
        return valide;
    }
}
