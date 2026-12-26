package com.dentacare.dao.jdbc;

import com.dentacare.exception.DaoException;
import com.dentacare.util.ConnectionManager;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Petits outils JDBC partagés par les DAO : requêtes préparées, paramètres, clés générées, transactions. */
final class JdbcUtil {

    private JdbcUtil() {
    }

    @FunctionalInterface
    interface Transaction<T> {
        T executer(Connection c) throws SQLException;
    }

    static Connection connexion() throws SQLException {
        return ConnectionManager.getInstance().getConnection();
    }

    /** Affecte les paramètres (types supportés : String, Long, Integer, Boolean, BigDecimal, LocalDate, LocalDateTime, null). */
    static void parametres(PreparedStatement ps, Object... valeurs) throws SQLException {
        for (int i = 0; i < valeurs.length; i++) {
            Object v = valeurs[i];
            int n = i + 1;
            if (v == null) {
                ps.setObject(n, null);
            } else if (v instanceof LocalDate d) {
                ps.setDate(n, Date.valueOf(d));
            } else if (v instanceof LocalDateTime t) {
                ps.setTimestamp(n, Timestamp.valueOf(t));
            } else {
                ps.setObject(n, v);
            }
        }
    }

    static <T> List<T> lister(String sql, RowMapper<T> mapper, Object... valeurs) {
        try (Connection c = connexion()) {
            return lister(c, sql, mapper, valeurs);
        } catch (SQLException e) {
            throw erreur("la lecture des données", e);
        }
    }

    static <T> List<T> lister(Connection c, String sql, RowMapper<T> mapper, Object... valeurs) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            parametres(ps, valeurs);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> liste = new ArrayList<>();
                while (rs.next()) {
                    liste.add(mapper.map(rs));
                }
                return liste;
            }
        }
    }

    static <T> Optional<T> trouver(String sql, RowMapper<T> mapper, Object... valeurs) {
        List<T> liste = lister(sql, mapper, valeurs);
        return liste.isEmpty() ? Optional.empty() : Optional.of(liste.get(0));
    }

    /** INSERT : retourne l'identifiant généré. */
    static long inserer(Connection c, String sql, Object... valeurs) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            parametres(ps, valeurs);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Aucun identifiant généré");
                }
                return keys.getLong(1);
            }
        }
    }

    static int modifier(Connection c, String sql, Object... valeurs) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            parametres(ps, valeurs);
            return ps.executeUpdate();
        }
    }

    static int modifier(String sql, Object... valeurs) {
        try (Connection c = connexion()) {
            return modifier(c, sql, valeurs);
        } catch (SQLException e) {
            throw erreur("la modification des données", e);
        }
    }

    /** Exécute le travail dans une transaction : commit si tout va bien, rollback sinon. */
    static <T> T transaction(Transaction<T> travail) {
        try (Connection c = connexion()) {
            c.setAutoCommit(false);
            try {
                T resultat = travail.executer(c);
                c.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw erreur("l'enregistrement des données", e);
        }
    }

    static DaoException erreur(String action, SQLException e) {
        String detail = e.getMessage() != null && e.getMessage().toLowerCase().contains("duplicate")
                ? " (valeur déjà existante)" : "";
        return new DaoException("Erreur d'accès à la base de données pendant " + action + detail + ".", e);
    }
}
