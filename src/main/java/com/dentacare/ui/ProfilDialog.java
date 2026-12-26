package com.dentacare.ui;

import com.dentacare.model.Utilisateur;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;
import com.dentacare.service.AuthService;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Mon profil : identité, rôle, droits, dernière connexion, mot de passe et code de secours. */
final class ProfilDialog extends JDialog {

    private final AuthService auth;
    private final Session session;
    private final ThemedLabel etatCode = new ThemedLabel("", ThemedLabel.Style.NOTE);

    ProfilDialog(Window parent, AuthService auth, Session session) {
        super(parent, "Mon profil", ModalityType.APPLICATION_MODAL);
        this.auth = auth;
        this.session = session;
        Utilisateur u = session.getUtilisateur();

        JPanel contenu = new FondPanel();
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBorder(new EmptyBorder(24, 28, 8, 28));

        ligne(contenu, new ThemedLabel(u.getNomComplet(), ThemedLabel.Style.TITRE), 0);
        ligne(contenu, new ThemedLabel(u.getRole().getLibelle() + "  ·  @" + u.getLogin(), ThemedLabel.Style.SOUS_TITRE), 2);
        String derniere = u.getConnexionPrecedente() == null ? "première connexion"
                : u.getConnexionPrecedente().format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRENCH));
        ligne(contenu, new ThemedLabel("Dernière connexion : " + derniere, ThemedLabel.Style.NOTE), 4);

        ligne(contenu, new ThemedLabel("Mes droits", ThemedLabel.Style.LIBELLE_CHAMP), 20);
        JPanel droits = new JPanel(new java.awt.GridLayout(0, 2, 8, 8));
        droits.setOpaque(false);
        for (boolean accorde : new boolean[]{true, false}) {
            for (Permission p : Permission.values()) {
                if (session.peut(p) == accorde) {
                    droits.add(tuile(libelle(p), accorde));
                }
            }
        }
        ligne(contenu, droits, 8);

        ligne(contenu, new ThemedLabel("Sécurité", ThemedLabel.Style.LIBELLE_CHAMP), 20);
        JButton mdp = new JButton("Changer mon mot de passe");
        mdp.addActionListener(e -> {
            MotDePasseDialog d = new MotDePasseDialog(this, auth);
            d.setVisible(true);
            if (d.isValide()) {
                Toast.succes(this.getOwner(), "Mot de passe modifié");
            }
        });
        JButton code = new JButton("Créer un code de secours");
        code.addActionListener(e -> creerCode());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        boutons.setOpaque(false);
        boutons.add(mdp);
        boutons.add(Box.createHorizontalStrut(8));
        boutons.add(code);
        boutons.setAlignmentX(LEFT_ALIGNMENT);
        ligne(contenu, boutons, 6);
        etatCode.setText(auth.aUnCodeSecours()
                ? "Un code de secours est actif. En créer un nouveau remplace l'ancien."
                : "Aucun code de secours : créez-en un pour pouvoir récupérer votre accès seul.");
        ligne(contenu, etatCode, 6);

        JButton fermer = Pages.principal("Fermer");
        fermer.addActionListener(e -> dispose());
        JPanel bas = new FondPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bas.setBorder(new EmptyBorder(8, 28, 20, 28));
        bas.add(fermer);

        setLayout(new BorderLayout());
        add(contenu, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(fermer);
        setMinimumSize(new Dimension(640, 0));
        pack();
        setLocationRelativeTo(parent);
    }

    /** Une case par droit, avec une coche ou un tiret dessinés (indépendants de la police). */
    private static javax.swing.JLabel tuile(String texte, boolean accorde) {
        java.awt.Color c = accorde ? Theme.succes() : Theme.texteSecondaire();
        javax.swing.JLabel l = new javax.swing.JLabel(texte) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Widgets.alpha(c, accorde ? 38 : 16));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                int y = getHeight() / 2;
                g2.setColor(c);
                g2.setStroke(new java.awt.BasicStroke(2.2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                if (accorde) {
                    g2.drawPolyline(new int[]{12, 16, 23}, new int[]{y, y + 4, y - 4}, 3);
                } else {
                    g2.drawLine(13, y, 22, y);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setForeground(accorde ? Theme.texte() : Theme.texteSecondaire());
        l.setBorder(new EmptyBorder(9, 32, 9, 10));
        return l;
    }

    private static void ligne(JPanel p, java.awt.Component c, int haut) {
        if (c instanceof javax.swing.JComponent jc) {
            jc.setAlignmentX(LEFT_ALIGNMENT);
        }
        p.add(Box.createVerticalStrut(haut));
        p.add(c);
    }

    private void creerCode() {
        JPasswordField champ = new JPasswordField(20);
        Object[] message = {"Confirmez votre mot de passe pour créer un code de secours :", champ};
        int choix = javax.swing.JOptionPane.showConfirmDialog(this, message, "Code de secours",
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE);
        if (choix != javax.swing.JOptionPane.OK_OPTION) {
            return;
        }
        String saisie = new String(champ.getPassword());
        UiTask.executer(() -> auth.genererCodeSecours(saisie), code -> {
            etatCode.setText("Un code de secours est actif. En créer un nouveau remplace l'ancien.");
            CodeSecoursDialog.afficher(this, code);
        }, t -> Pages.erreur(this, t));
    }

    private static String libelle(Permission p) {
        return switch (p) {
            case GERER_UTILISATEURS -> "Gérer les comptes utilisateurs";
            case CREER_MODIFIER_PATIENT -> "Créer et modifier des patients";
            case CONSULTER_DOSSIER -> "Consulter le dossier médical";
            case ARCHIVER_PATIENT -> "Archiver un patient";
            case GERER_RDV -> "Planifier et gérer les rendez-vous";
            case CONSULTER_AGENDA -> "Consulter l'agenda";
            case SAISIR_ACTES -> "Saisir les actes réalisés";
            case FACTURER -> "Facturer et encaisser";
            case SUIVRE_IMPAYES -> "Suivre les impayés";
            case GERER_CATALOGUE -> "Gérer le catalogue et les tarifs";
            case CONSULTER_STATS -> "Consulter les statistiques";
        };
    }

    private static final class CodeSecoursDialog {
        static void afficher(java.awt.Component parent, String code) {
            javax.swing.JTextField champ = new javax.swing.JTextField(code);
            champ.setEditable(false);
            champ.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
            champ.setFont(champ.getFont().deriveFont(Font.BOLD, 22f));
            champ.setForeground(Theme.accent());
            Object[] message = {"Voici votre code de secours. Notez-le maintenant : il ne sera plus affiché\n"
                    + "et ne fonctionne qu'une seule fois.", champ};
            javax.swing.JOptionPane.showMessageDialog(parent, message, "Code de secours",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
        }
    }

}
