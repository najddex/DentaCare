package com.dentacare.util;

import com.dentacare.config.AppConfig;
import com.dentacare.config.JdbcConnectionFactory;
import com.dentacare.exception.DaoException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prépare la base au démarrage, sans aucune manipulation manuelle :
 * <ol>
 *   <li>crée la base {@code dentacare} si elle n'existe pas ;</li>
 *   <li>exécute {@code db/schema.sql} (tables créées seulement si absentes) ;</li>
 *   <li>migre une base du Sprint 1 (ajoute {@code patient.date_creation} si elle manque) ;</li>
 *   <li>à la toute première utilisation (table utilisateur vide), charge {@code db/seed.sql}
 *       (comptes de démonstration, catalogue d'actes, quelques patients).</li>
 * </ol>
 * Les données existantes ne sont jamais supprimées ni écrasées.
 */
public final class DatabaseInitializer {

    private static final Pattern URL_BASE = Pattern.compile("^(jdbc:[a-z]+://[^/]+/)([^?;]*)(.*)$", Pattern.CASE_INSENSITIVE);
    private static boolean fait;

    private DatabaseInitializer() {
    }

    /** Idempotent : ne fait le travail qu'une fois par lancement de l'application. */
    public static synchronized void preparer() {
        if (fait) {
            return;
        }
        Properties config = AppConfig.charger();
        try {
            creerBaseSiAbsente(config);
            try (Connection c = JdbcConnectionFactory.createConnection(config)) {
                executerScript(c, lire("/db/schema.sql"));
                migrer(c);
                if (tableVide(c, "utilisateur")) {
                    executerScript(c, lire("/db/seed.sql"));
                }
            }
            fait = true;
        } catch (SQLException e) {
            throw new DaoException("Impossible de préparer la base de données : " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ étapes

    private static void creerBaseSiAbsente(Properties config) throws SQLException {
        String url = config.getProperty("dataSource.url", "");
        Matcher m = URL_BASE.matcher(url);
        if (!m.matches() || m.group(2).isEmpty()) {
            return; // pas de nom de base dans l'URL : rien à créer
        }
        String nomBase = m.group(2);
        if (!nomBase.matches("[A-Za-z0-9_]+")) {
            throw new SQLException("Nom de base invalide : " + nomBase);
        }
        Properties sansBase = new Properties();
        sansBase.putAll(config);
        sansBase.setProperty("dataSource.url", m.group(1) + m.group(3));
        try (Connection c = JdbcConnectionFactory.createConnection(sansBase);
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS " + nomBase
                    + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
    }

    /** Migrations des bases créées par une version précédente. */
    private static void migrer(Connection c) throws SQLException {
        if (!colonneExiste(c, "utilisateur", "derniere_connexion")) {
            try (Statement st = c.createStatement()) {
                st.executeUpdate("ALTER TABLE utilisateur ADD COLUMN derniere_connexion DATETIME NULL");
            }
        }
        if (!colonneExiste(c, "utilisateur", "code_secours_hash")) {
            try (Statement st = c.createStatement()) {
                st.executeUpdate("ALTER TABLE utilisateur ADD COLUMN code_secours_hash VARCHAR(100) NULL");
            }
        }
        if (!colonneExiste(c, "patient", "date_creation")) {
            try (Statement st = c.createStatement()) {
                st.executeUpdate("ALTER TABLE patient ADD COLUMN date_creation DATE");
                st.executeUpdate("UPDATE patient SET date_creation = CURRENT_DATE WHERE date_creation IS NULL");
            }
        }
        // etat_dent créée par une ancienne version de l'écran dentiste : colonnes ajoutées au fil du temps
        String[][] colonnes = {{"poche", "INT NOT NULL DEFAULT 0"}, {"traitement", "VARCHAR(40)"},
                {"dentiste_id", "BIGINT"}, {"maj", "DATETIME"}};
        for (String[] col : colonnes) {
            if (!colonneExiste(c, "etat_dent", col[0])) {
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("ALTER TABLE etat_dent ADD COLUMN " + col[0] + " " + col[1]);
                }
            }
        }
    }

    private static boolean colonneExiste(Connection c, String table, String colonne) throws SQLException {
        DatabaseMetaData md = c.getMetaData();
        for (String t : new String[]{table, table.toUpperCase(Locale.ROOT)}) {
            try (ResultSet rs = md.getColumns(c.getCatalog(), null, t, colonne)) {
                if (rs.next()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean tableVide(Connection c, String table) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() && rs.getLong(1) == 0;
        }
    }

    // ------------------------------------------------------------------ scripts SQL

    private static String lire(String ressource) {
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream(ressource)) {
            if (in == null) {
                throw new DaoException("Script SQL introuvable dans l'application : " + ressource, null);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DaoException("Lecture de " + ressource + " impossible", e);
        }
    }

    private static void executerScript(Connection c, String script) throws SQLException {
        try (Statement st = c.createStatement()) {
            for (String requete : decouper(script)) {
                String debut = requete.toUpperCase(Locale.ROOT);
                if (debut.startsWith("CREATE DATABASE") || debut.startsWith("USE ")) {
                    continue; // la connexion cible déjà la bonne base
                }
                st.execute(requete);
            }
        }
    }

    /** Découpe un script en requêtes : ignore les commentaires {@code --} et respecte les chaînes entre quotes. */
    static List<String> decouper(String script) {
        List<String> requetes = new ArrayList<>();
        StringBuilder courante = new StringBuilder();
        boolean quote = false;
        boolean backtick = false;
        for (int i = 0; i < script.length(); i++) {
            char ch = script.charAt(i);
            if (!quote && !backtick && ch == '-' && i + 1 < script.length() && script.charAt(i + 1) == '-') {
                while (i < script.length() && script.charAt(i) != '\n') {
                    i++;
                }
                courante.append('\n');
                continue;
            }
            if (ch == '\'' && !backtick) {
                quote = !quote;
            } else if (ch == '`' && !quote) {
                backtick = !backtick;
            }
            if (ch == ';' && !quote && !backtick) {
                ajouter(requetes, courante);
                courante.setLength(0);
            } else {
                courante.append(ch);
            }
        }
        ajouter(requetes, courante);
        return requetes;
    }

    private static void ajouter(List<String> requetes, StringBuilder sb) {
        String r = sb.toString().trim();
        if (!r.isEmpty()) {
            requetes.add(r);
        }
    }
}
