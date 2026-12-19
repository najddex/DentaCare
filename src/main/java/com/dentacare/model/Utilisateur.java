package com.dentacare.model;

/** Compte d'accès à l'application (administrateur, dentiste ou secrétaire). */
public class Utilisateur {

    private long id;
    private String login;
    private String passwordHash;
    private String nomComplet;
    private Role role;
    private boolean actif = true;
    private java.time.LocalDateTime derniereConnexion;
    private String codeSecoursHash;
    /** Connexion précédente (non persistée) : renseignée à l'ouverture de session pour l'affichage du profil. */
    private java.time.LocalDateTime connexionPrecedente;

    public Utilisateur() {
    }

    public Utilisateur(String login, String passwordHash, String nomComplet, Role role) {
        this.login = login;
        this.passwordHash = passwordHash;
        this.nomComplet = nomComplet;
        this.role = role;
    }

    public java.time.LocalDateTime getDerniereConnexion() {
        return derniereConnexion;
    }

    public void setDerniereConnexion(java.time.LocalDateTime derniereConnexion) {
        this.derniereConnexion = derniereConnexion;
    }

    public java.time.LocalDateTime getConnexionPrecedente() {
        return connexionPrecedente;
    }

    public void setConnexionPrecedente(java.time.LocalDateTime connexionPrecedente) {
        this.connexionPrecedente = connexionPrecedente;
    }

    public String getCodeSecoursHash() {
        return codeSecoursHash;
    }

    public void setCodeSecoursHash(String codeSecoursHash) {
        this.codeSecoursHash = codeSecoursHash;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNomComplet() {
        return nomComplet;
    }

    public void setNomComplet(String nomComplet) {
        this.nomComplet = nomComplet;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    @Override
    public String toString() {
        return nomComplet + " (" + login + ")";
    }
}
