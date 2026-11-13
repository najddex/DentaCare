package com.dentacare.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Point unique d'accès aux connexions JDBC (singleton).
 *
 * <p>Ordre de lecture de la configuration (le dernier gagne) :
 * <ol>
 *   <li>{@code db.properties} (dans le jar, valeurs par défaut) ;</li>
 *   <li>{@code db.local.properties} (à la racine du projet, ignoré par git) ;</li>
 *   <li>propriétés système {@code -Ddb.url=... -Ddb.user=... -Ddb.password=...}.</li>
 * </ol>
 */
public final class ConnectionManager {

    private static final String DEFAULTS = "/db.properties";
    private static final Path LOCAL_FILE = Path.of("db.local.properties");

    private static final ConnectionManager INSTANCE = new ConnectionManager();

    private final String url;
    private final String user;
    private final String password;

    private ConnectionManager() {
        Properties props = new Properties();
        try (InputStream in = ConnectionManager.class.getResourceAsStream(DEFAULTS)) {
            if (in == null) {
                throw new IllegalStateException("Fichier de configuration introuvable : " + DEFAULTS);
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de " + DEFAULTS + " impossible", e);
        }
        if (Files.isRegularFile(LOCAL_FILE)) {
            try (InputStream in = Files.newInputStream(LOCAL_FILE)) {
                props.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Lecture de " + LOCAL_FILE + " impossible", e);
            }
        }
        this.url = System.getProperty("db.url", props.getProperty("db.url"));
        this.user = System.getProperty("db.user", props.getProperty("db.user", "root"));
        this.password = System.getProperty("db.password", props.getProperty("db.password", ""));
    }

    public static ConnectionManager getInstance() {
        return INSTANCE;
    }

    /** Ouvre une nouvelle connexion ; l'appelant doit la fermer (try-with-resources). */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Vrai si la base est joignable avec la configuration actuelle. */
    public boolean testerConnexion() {
        try (Connection c = getConnection()) {
            return c.isValid(3);
        } catch (SQLException e) {
            return false;
        }
    }

    public String getUrl() {
        return url;
    }
}
