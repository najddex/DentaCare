package com.dentacare.util;

import org.mindrot.jbcrypt.BCrypt;

/** Hachage et vérification des mots de passe avec BCrypt (sel aléatoire intégré au hash). */
public final class PasswordHasher {

    private static final int COST = 12;

    private PasswordHasher() {
    }

    /** Retourne le hash BCrypt du mot de passe (60 caractères, différent à chaque appel). */
    public static String hash(String motDePasse) {
        return BCrypt.hashpw(motDePasse, BCrypt.gensalt(COST));
    }

    /** Vrai si le mot de passe correspond au hash. Un hash invalide ou null donne faux. */
    public static boolean verify(String motDePasse, String hash) {
        if (motDePasse == null || hash == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(motDePasse, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Effectue une vérification sans enjeu : utilisée quand l'identifiant n'existe pas, pour que
     * la durée de la réponse ne révèle pas si le compte existe.
     */
    public static void verifierFactice(String motDePasse) {
        verify(motDePasse, Factice.HASH);
    }

    private static final class Factice {
        static final String HASH = hash("mot-de-passe-factice");
    }
}
