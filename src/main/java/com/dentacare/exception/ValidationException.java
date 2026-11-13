package com.dentacare.exception;

/** Une règle de gestion ou une validation de saisie n'est pas respectée. */
public class ValidationException extends DentaCareException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
