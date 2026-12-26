package com.dentacare.util;

import com.dentacare.config.AppConfig;
import com.dentacare.config.JdbcConnectionFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Point unique d'accès aux connexions JDBC (singleton). La configuration vient de
 * {@code application.properties} (clés {@code dataSource.*}, voir {@link AppConfig}) et les
 * connexions sont créées par {@link JdbcConnectionFactory}.
 */
public final class ConnectionManager {

    private static final ConnectionManager INSTANCE = new ConnectionManager();

    private final Properties config = AppConfig.charger();

    private ConnectionManager() {
    }

    public static ConnectionManager getInstance() {
        return INSTANCE;
    }

    /** Ouvre une nouvelle connexion ; l'appelant doit la fermer (try-with-resources). */
    public Connection getConnection() throws SQLException {
        return JdbcConnectionFactory.createConnection(config);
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
        return config.getProperty("dataSource.url");
    }
}
