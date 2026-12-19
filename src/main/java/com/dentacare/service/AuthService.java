package com.dentacare.service;

import com.dentacare.dao.UtilisateurDao;
import com.dentacare.exception.AuthenticationException;
import com.dentacare.exception.ValidationException;
import com.dentacare.model.Role;
import com.dentacare.model.Utilisateur;
import com.dentacare.security.Permission;
import com.dentacare.security.Session;
import com.dentacare.util.PasswordHasher;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Module Auth : connexion, verrouillage, gestion des utilisateurs (AUTH-1 à AUTH-5, RG1, RG10).
 */
public class AuthService {

    public static final int MAX_ECHECS = 5;
    public static final Duration DUREE_VERROUILLAGE = Duration.ofMinutes(5);
    public static final int LONGUEUR_MIN_MOT_DE_PASSE = 8;

    /** Message volontairement générique : il ne dit pas si c'est l'identifiant ou le mot de passe. */
    public static final String MESSAGE_ECHEC = "Identifiant ou mot de passe incorrect.";

    private static final Pattern FORMAT_LOGIN = Pattern.compile("[a-z0-9._-]{3,30}");

    private final UtilisateurDao utilisateurDao;
    private final Session session;
    private final Clock horloge;
    private final Map<String, Tentatives> tentatives = new ConcurrentHashMap<>();

    public AuthService(UtilisateurDao utilisateurDao, Session session) {
        this(utilisateurDao, session, Clock.systemDefaultZone());
    }

    /** Constructeur avec horloge injectable (tests du verrouillage). */
    public AuthService(UtilisateurDao utilisateurDao, Session session, Clock horloge) {
        this.utilisateurDao = utilisateurDao;
        this.session = session;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------ connexion

    /**
     * Ouvre la session si les identifiants sont valides.
     *
     * @throws AuthenticationException identifiants incorrects, compte désactivé ou verrouillé
     */
    public Utilisateur login(String login, String motDePasse) {
        String cle = normaliser(login);
        verifierNonVerrouille(cle);

        Optional<Utilisateur> trouve = cle.isEmpty() ? Optional.empty() : utilisateurDao.findByLogin(cle);
        boolean valide;
        if (trouve.isPresent()) {
            valide = PasswordHasher.verify(motDePasse, trouve.get().getPasswordHash()) && trouve.get().isActif();
        } else {
            PasswordHasher.verifierFactice(motDePasse);
            valide = false;
        }

        if (!valide) {
            enregistrerEchec(cle);
            throw new AuthenticationException(MESSAGE_ECHEC);
        }
        tentatives.remove(cle);
        Utilisateur connecte = trouve.get();
        connecte.setConnexionPrecedente(connecte.getDerniereConnexion());
        connecte.setDerniereConnexion(java.time.LocalDateTime.now(horloge));
        try {
            utilisateurDao.update(connecte);
        } catch (RuntimeException ignoree) {
            // la date de dernière connexion n'est pas vitale : on n'empêche pas la connexion
        }
        session.ouvrir(connecte);
        return connecte;
    }

    public void logout() {
        session.fermer();
    }

    // ------------------------------------------------ compte personnel (profil, mot de passe, code de secours)

    /** Change le mot de passe de l'utilisateur connecté après vérification de l'ancien. */
    public void changerMonMotDePasse(String ancien, String nouveau, String confirmation) {
        Utilisateur moi = utilisateurConnecte();
        if (ancien == null || !PasswordHasher.verify(ancien, moi.getPasswordHash())) {
            throw new ValidationException("L'ancien mot de passe est incorrect.");
        }
        validerMotDePasse(nouveau);
        if (!nouveau.equals(confirmation)) {
            throw new ValidationException("La confirmation ne correspond pas au nouveau mot de passe.");
        }
        if (nouveau.equals(ancien)) {
            throw new ValidationException("Le nouveau mot de passe doit être différent de l'ancien.");
        }
        moi.setPasswordHash(PasswordHasher.hash(nouveau));
        utilisateurDao.update(moi);
    }

    /**
     * Génère un code de secours à usage unique (affiché une seule fois ; seul son hash est conservé).
     * Il remplace le code précédent et permet de redéfinir le mot de passe sans administrateur.
     */
    public String genererCodeSecours(String motDePasse) {
        Utilisateur moi = utilisateurConnecte();
        if (motDePasse == null || !PasswordHasher.verify(motDePasse, moi.getPasswordHash())) {
            throw new ValidationException("Mot de passe incorrect : le code de secours n'a pas été créé.");
        }
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        java.security.SecureRandom hasard = new java.security.SecureRandom();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            if (i > 0 && i % 4 == 0) {
                code.append('-');
            }
            code.append(alphabet.charAt(hasard.nextInt(alphabet.length())));
        }
        moi.setCodeSecoursHash(PasswordHasher.hash(code.toString()));
        utilisateurDao.update(moi);
        return code.toString();
    }

    public boolean aUnCodeSecours() {
        String hash = utilisateurConnecte().getCodeSecoursHash();
        return hash != null && !hash.isBlank();
    }

    /** Mot de passe oublié : identifiant + code de secours (usage unique) + nouveau mot de passe. */
    public void reinitialiserAvecCode(String login, String code, String nouveau, String confirmation) {
        String cle = normaliser(login);
        verifierNonVerrouille(cle);
        Optional<Utilisateur> trouve = cle.isEmpty() ? Optional.empty() : utilisateurDao.findByLogin(cle);
        String saisi = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        boolean valide = trouve.isPresent() && trouve.get().isActif()
                && trouve.get().getCodeSecoursHash() != null && !trouve.get().getCodeSecoursHash().isBlank()
                && PasswordHasher.verify(saisi, trouve.get().getCodeSecoursHash());
        if (!valide) {
            enregistrerEchec(cle);
            throw new AuthenticationException("Identifiant ou code de secours incorrect.");
        }
        validerMotDePasse(nouveau);
        if (!nouveau.equals(confirmation)) {
            throw new ValidationException("La confirmation ne correspond pas au nouveau mot de passe.");
        }
        Utilisateur u = trouve.get();
        u.setPasswordHash(PasswordHasher.hash(nouveau));
        u.setCodeSecoursHash(null); // usage unique
        utilisateurDao.update(u);
        tentatives.remove(cle);
    }

    private Utilisateur utilisateurConnecte() {
        Utilisateur u = session.getUtilisateur();
        if (u == null) {
            throw new AuthenticationException("Session expirée : reconnectez-vous.");
        }
        return u;
    }

    // ------------------------------------------------ gestion des utilisateurs

    public List<Utilisateur> listerUtilisateurs() {
        session.exiger(Permission.GERER_UTILISATEURS);
        return utilisateurDao.findAll();
    }

    public Utilisateur creerUtilisateur(String login, String nomComplet, String motDePasse, Role role) {
        session.exiger(Permission.GERER_UTILISATEURS);
        String cle = normaliser(login);
        if (!FORMAT_LOGIN.matcher(cle).matches()) {
            throw new ValidationException(
                    "L'identifiant doit contenir de 3 à 30 caractères : lettres, chiffres, point, tiret ou underscore.");
        }
        if (nomComplet == null || nomComplet.isBlank()) {
            throw new ValidationException("Le nom complet est obligatoire.");
        }
        if (role == null) {
            throw new ValidationException("Le rôle est obligatoire.");
        }
        validerMotDePasse(motDePasse);
        if (utilisateurDao.findByLogin(cle).isPresent()) {
            throw new ValidationException("Cet identifiant est déjà utilisé.");
        }
        Utilisateur u = new Utilisateur(cle, PasswordHasher.hash(motDePasse), nomComplet.trim(), role);
        return utilisateurDao.save(u);
    }

    /** Active ou désactive un compte. Un administrateur ne peut pas désactiver son propre compte. */
    public void changerEtat(long id, boolean actif) {
        session.exiger(Permission.GERER_UTILISATEURS);
        if (!actif && session.getUtilisateur().getId() == id) {
            throw new ValidationException("Vous ne pouvez pas désactiver votre propre compte.");
        }
        Utilisateur u = trouver(id);
        u.setActif(actif);
        utilisateurDao.update(u);
    }

    /** Définit un nouveau mot de passe et déverrouille le compte. */
    public void reinitialiserMotDePasse(long id, String nouveauMotDePasse) {
        session.exiger(Permission.GERER_UTILISATEURS);
        validerMotDePasse(nouveauMotDePasse);
        Utilisateur u = trouver(id);
        u.setPasswordHash(PasswordHasher.hash(nouveauMotDePasse));
        utilisateurDao.update(u);
        tentatives.remove(normaliser(u.getLogin()));
    }

    // ---------------------------------------------------------------- privé

    private Utilisateur trouver(long id) {
        return utilisateurDao.findById(id).orElseThrow(() -> new ValidationException("Utilisateur introuvable."));
    }

    private void validerMotDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new ValidationException(
                    "Le mot de passe doit contenir au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caractères.");
        }
    }

    private static String normaliser(String login) {
        return login == null ? "" : login.trim().toLowerCase(Locale.ROOT);
    }

    private void verifierNonVerrouille(String cle) {
        Tentatives t = tentatives.get(cle);
        if (t == null || t.verrouilleJusqua == null) {
            return;
        }
        Instant maintenant = horloge.instant();
        if (maintenant.isBefore(t.verrouilleJusqua)) {
            long minutes = Math.max(1, (Duration.between(maintenant, t.verrouilleJusqua).getSeconds() + 59) / 60);
            throw new AuthenticationException(
                    "Trop de tentatives échouées. Réessayez dans " + minutes + " minute" + (minutes > 1 ? "s" : "") + ".");
        }
        tentatives.remove(cle, t); // le verrouillage est terminé
    }

    private void enregistrerEchec(String cle) {
        tentatives.compute(cle, (k, t) -> {
            Tentatives n = (t == null) ? new Tentatives() : t;
            n.echecs++;
            if (n.echecs >= MAX_ECHECS) {
                n.verrouilleJusqua = horloge.instant().plus(DUREE_VERROUILLAGE);
            }
            return n;
        });
    }

    private static final class Tentatives {
        int echecs;
        Instant verrouilleJusqua;
    }
}
