package com.dentacare.dao.jdbc;

import com.dentacare.dao.UtilisateurDao;
import com.dentacare.exception.DaoException;
import com.dentacare.model.Role;
import com.dentacare.model.Utilisateur;
import com.dentacare.util.ConnectionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC de {@link UtilisateurDao} (requêtes préparées uniquement). */
public class UtilisateurDaoJdbc implements UtilisateurDao {

    private static final String COLONNES = "id, login, password_hash, nom_complet, role, actif, derniere_connexion, code_secours_hash";

    @Override
    public Utilisateur save(Utilisateur u) {
        String sql = "INSERT INTO utilisateur (login, password_hash, nom_complet, role, actif) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = ConnectionManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getLogin());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getNomComplet());
            ps.setString(4, u.getRole().name());
            ps.setBoolean(5, u.isActif());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    u.setId(keys.getLong(1));
                }
            }
            return u;
        } catch (SQLException e) {
            throw erreur("l'enregistrement de l'utilisateur", e);
        }
    }

    @Override
    public Optional<Utilisateur> findById(Long id) {
        return trouverUn("SELECT " + COLONNES + " FROM utilisateur WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public Optional<Utilisateur> findByLogin(String login) {
        return trouverUn("SELECT " + COLONNES + " FROM utilisateur WHERE login = ?", ps -> ps.setString(1, login));
    }

    @Override
    public List<Utilisateur> findAll() {
        String sql = "SELECT " + COLONNES + " FROM utilisateur ORDER BY login";
        try (Connection c = ConnectionManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Utilisateur> liste = new ArrayList<>();
            while (rs.next()) {
                liste.add(mapper(rs));
            }
            return liste;
        } catch (SQLException e) {
            throw erreur("la lecture des utilisateurs", e);
        }
    }

    @Override
    public void update(Utilisateur u) {
        String sql = "UPDATE utilisateur SET login = ?, password_hash = ?, nom_complet = ?, role = ?, actif = ?, derniere_connexion = ?, code_secours_hash = ? WHERE id = ?";
        try (Connection c = ConnectionManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getLogin());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getNomComplet());
            ps.setString(4, u.getRole().name());
            ps.setBoolean(5, u.isActif());
            ps.setTimestamp(6, u.getDerniereConnexion() == null ? null : java.sql.Timestamp.valueOf(u.getDerniereConnexion()));
            ps.setString(7, u.getCodeSecoursHash());
            ps.setLong(8, u.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw erreur("la mise à jour de l'utilisateur", e);
        }
    }

    @Override
    public void delete(Long id) {
        try (Connection c = ConnectionManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM utilisateur WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw erreur("la suppression de l'utilisateur", e);
        }
    }

    // ---------------------------------------------------------------- outils

    @FunctionalInterface
    private interface Parametres {
        void appliquer(PreparedStatement ps) throws SQLException;
    }

    private Optional<Utilisateur> trouverUn(String sql, Parametres parametres) {
        try (Connection c = ConnectionManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            parametres.appliquer(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw erreur("la lecture de l'utilisateur", e);
        }
    }

    private Utilisateur mapper(ResultSet rs) throws SQLException {
        Utilisateur u = new Utilisateur();
        u.setId(rs.getLong("id"));
        u.setLogin(rs.getString("login"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setNomComplet(rs.getString("nom_complet"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setActif(rs.getBoolean("actif"));
        java.sql.Timestamp ts = rs.getTimestamp("derniere_connexion");
        u.setDerniereConnexion(ts == null ? null : ts.toLocalDateTime());
        u.setCodeSecoursHash(rs.getString("code_secours_hash"));
        return u;
    }

    private DaoException erreur(String action, SQLException e) {
        return new DaoException("Erreur d'accès à la base de données pendant " + action + ".", e);
    }
}
