package com.dentacare.exception;

/** Exception de base de l'application : son message est destiné à être affiché à l'utilisateur. */
public class DentaCareException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DentaCareException(String message) {
        super(message);
    }

    public DentaCareException(String message, Throwable cause) {
        super(message, cause);
    }
}
