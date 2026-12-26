package com.dentacare.exception;

/** L'utilisateur connecté n'a pas le droit d'effectuer l'action demandée. */
public class AccessDeniedException extends DentaCareException {

    private static final long serialVersionUID = 1L;

    public AccessDeniedException(String message) {
        super(message);
    }
}
