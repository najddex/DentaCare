package com.dentacare.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Crée les connexions JDBC à partir des paramètres {@code dataSource.*} de application.properties.
 * Centralise : chargement du pilote, URL, utilisateur et mot de passe.
 */
public final class JdbcConnectionFactory {

    private JdbcConnectionFactory() {
    }

    /** Ouvre une nouvelle connexion ; l'appelant doit la fermer (try-with-resources). */
    public static Connection createConnection(Properties properties) throws SQLException {
        String driver = properties.getProperty("dataSource.driver", "").trim();
        String url = obligatoire(properties, "dataSource.url");
        String user = properties.getProperty("dataSource.user", "root").trim();
        String pass = properties.getProperty("dataSource.pass", "");

        if (!driver.isEmpty()) {
            try {
                Class.forName(driver);
            } catch (ClassNotFoundException e) {
                throw new SQLException("Pilote JDBC introuvable : " + driver, e);
            }
        }
        return DriverManager.getConnection(url, user, pass);
    }

    private static String obligatoire(Properties properties, String cle) {
        String valeur = properties.getProperty(cle);
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalStateException("Propriété obligatoire absente : " + cle);
        }
        return valeur.trim();
    }
}
