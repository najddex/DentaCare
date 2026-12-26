package com.dentacare.security;

import com.dentacare.model.Role;

import java.util.EnumSet;
import java.util.Set;

import static com.dentacare.model.Role.ADMIN;
import static com.dentacare.model.Role.DENTISTE;
import static com.dentacare.model.Role.SECRETAIRE;

/**
 * Droits par rôle : reprend exactement le tableau « Droits par rôle » du cahier des charges (§ 5).
 * « Se connecter » est autorisé à tous les rôles et n'a donc pas de permission dédiée.
 */
public enum Permission {

    GERER_UTILISATEURS(ADMIN),
    CREER_MODIFIER_PATIENT(ADMIN, DENTISTE, SECRETAIRE),
    CONSULTER_DOSSIER(ADMIN, DENTISTE),
    ARCHIVER_PATIENT(ADMIN, DENTISTE),
    GERER_RDV(ADMIN, DENTISTE, SECRETAIRE),
    CONSULTER_AGENDA(ADMIN, DENTISTE, SECRETAIRE),
    SAISIR_ACTES(DENTISTE),
    FACTURER(ADMIN, SECRETAIRE),
    SUIVRE_IMPAYES(ADMIN, SECRETAIRE),
    GERER_CATALOGUE(ADMIN),
    CONSULTER_STATS(ADMIN, DENTISTE);

    private final Set<Role> roles;

    Permission(Role first, Role... others) {
        this.roles = EnumSet.of(first, others);
    }

    public boolean autorise(Role role) {
        return role != null && roles.contains(role);
    }
}
