package com.dentacare.dao;

import com.dentacare.model.Utilisateur;

import java.util.Optional;

public interface UtilisateurDao extends GenericDao<Utilisateur, Long> {

    /** Recherche un compte par son identifiant de connexion. */
    Optional<Utilisateur> findByLogin(String login);
}
