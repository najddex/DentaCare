package com.dentacare.ui;

import com.dentacare.exception.ValidationException;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Formats d'affichage et de saisie (dates jj/MM/aaaa, montants en MAD). */
final class Formats {

    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formats() {
    }

    static String date(LocalDate d) {
        return d == null ? "" : d.format(DATE);
    }

    static String heure(LocalDateTime t) {
        return t == null ? "" : t.format(HEURE);
    }

    static String dateHeure(LocalDateTime t) {
        return t == null ? "" : t.format(DATE_HEURE);
    }

    /** Saisie obligatoire jj/MM/aaaa. */
    static LocalDate lireDate(String texte, String champ) {
        String t = texte == null ? "" : texte.trim();
        if (t.isEmpty()) {
            throw new ValidationException(champ + " est obligatoire (format jj/mm/aaaa).");
        }
        try {
            return LocalDate.parse(t, DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException(champ + " n'est pas une date valide (format jj/mm/aaaa).");
        }
    }

    static LocalTime lireHeure(String texte) {
        try {
            return LocalTime.parse(texte.trim(), HEURE);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new ValidationException("L'heure n'est pas valide (format hh:mm).");
        }
    }

    /** Montant saisi avec virgule ou point décimal. */
    static BigDecimal lireMontant(String texte, String champ) {
        String t = texte == null ? "" : texte.trim().replace(" ", "").replace(',', '.');
        if (t.isEmpty()) {
            throw new ValidationException(champ + " est obligatoire.");
        }
        try {
            return new BigDecimal(t);
        } catch (NumberFormatException e) {
            throw new ValidationException(champ + " n'est pas un nombre valide.");
        }
    }

    static String montant(BigDecimal m) {
        DecimalFormat f = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.FRANCE));
        return f.format(m == null ? BigDecimal.ZERO : m).replace(' ', ' ').replace(' ', ' ') + " MAD";
    }
}
