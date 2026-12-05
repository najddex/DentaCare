package com.dentacare.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Lecture de la configuration. Ordre (le dernier gagne) :
 * <ol>
 *   <li>{@code application.properties} (dans le jar, valeurs par défaut) ;</li>
 *   <li>{@code db.local.properties} à la racine du projet (ignoré par git, propre à chaque membre) ;</li>
 *   <li>propriétés système {@code -DdataSource.url=... -DdataSource.user=... -DdataSource.pass=...}
 *       (les anciens noms {@code -Ddb.url / db.user / db.password} restent acceptés).</li>
 * </ol>
 */
public final class AppConfig {

    private static final String DEFAUTS = "/application.properties";
    private static final Path FICHIER_LOCAL = Path.of("db.local.properties");

    private AppConfig() {
    }

    public static Properties charger() {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream(DEFAUTS)) {
            if (in == null) {
                throw new IllegalStateException("Fichier de configuration introuvable : " + DEFAUTS);
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de " + DEFAUTS + " impossible", e);
        }
        if (Files.isRegularFile(FICHIER_LOCAL)) {
            try (InputStream in = Files.newInputStream(FICHIER_LOCAL)) {
                Properties local = new Properties();
                local.load(in);
                // compatibilité avec les anciens noms de clés
                renommer(local, "db.url", "dataSource.url");
                renommer(local, "db.user", "dataSource.user");
                renommer(local, "db.password", "dataSource.pass");
                props.putAll(local);
            } catch (IOException e) {
                throw new IllegalStateException("Lecture de " + FICHIER_LOCAL + " impossible", e);
            }
        }
        surcharge(props, "dataSource.url", "db.url");
        surcharge(props, "dataSource.user", "db.user");
        surcharge(props, "dataSource.pass", "db.password");
        return props;
    }

    private static void renommer(Properties p, String ancien, String nouveau) {
        if (p.containsKey(ancien) && !p.containsKey(nouveau)) {
            p.setProperty(nouveau, p.getProperty(ancien));
        }
    }

    private static void surcharge(Properties props, String cle, String ancienneCle) {
        String valeur = System.getProperty(cle, System.getProperty(ancienneCle));
        if (valeur != null) {
            props.setProperty(cle, valeur);
        }
    }
}
