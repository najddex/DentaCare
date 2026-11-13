package com.dentacare.exception;

/** Échec de connexion (identifiants incorrects, compte désactivé ou verrouillé). */
public class AuthenticationException extends DentaCareException {

    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message) {
        super(message);
    }
}
