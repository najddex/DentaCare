package com.dentacare.exception;

/** Erreur d'accès aux données (enveloppe les SQLException de la couche JDBC). */
public class DaoException extends DentaCareException {

    private static final long serialVersionUID = 1L;

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
