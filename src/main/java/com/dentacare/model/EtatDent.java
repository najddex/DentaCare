package com.dentacare.model;

import java.time.LocalDateTime;

/**
 * État d'une dent d'un patient (numérotation FDI).
 *
 * @param dentiste nom du dentiste qui a enregistré la fiche, null si inconnu
 * @param maj      date du dernier enregistrement, null si inconnue
 */
public record EtatDent(int dent, String etat, String note, int poche, String traitement,
                       String dentiste, LocalDateTime maj) {
}
