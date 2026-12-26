package com.dentacare.ui;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/** Petits utilitaires d'interface (chargement des images). */
final class Ui {

    private static BufferedImage icone;

    private Ui() {
    }

    /** Icône de l'application (dent sur pastille bleue), image d'origine. */
    static synchronized Image iconeApplication() {
        if (icone == null) {
            try (InputStream in = Ui.class.getResourceAsStream("/images/icone.png")) {
                icone = (in == null) ? new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB) : ImageIO.read(in);
            } catch (IOException e) {
                icone = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            }
        }
        return icone;
    }

    /** Icône redimensionnée à la hauteur demandée (proportions conservées). */
    static ImageIcon iconeApplication(int hauteur) {
        Image source = iconeApplication();
        int largeur = Math.max(1, Math.round(source.getWidth(null) * (float) hauteur / source.getHeight(null)));
        return new ImageIcon(source.getScaledInstance(largeur, hauteur, Image.SCALE_SMOOTH));
    }
}
