package com.dentacare.dao.jdbc;

import com.dentacare.dao.ActeDao;
import com.dentacare.model.Acte;

import java.util.List;
import java.util.Optional;

/** Implémentation JDBC du catalogue d'actes. */
public class ActeDaoJdbc implements ActeDao {

    private static final String SELECT = "SELECT " + RowMappers.ACTE_COLS + " FROM acte a ";

    @Override
    public Acte save(Acte a) {
        return JdbcUtil.transaction(c -> {
            a.setId(JdbcUtil.inserer(c, "INSERT INTO acte (libelle, prix) VALUES (?, ?)", a.getLibelle(), a.getPrix()));
            return a;
        });
    }

    @Override
    public Optional<Acte> findById(Long id) {
        return JdbcUtil.trouver(SELECT + "WHERE a.id = ?", RowMappers::acte, id);
    }

    @Override
    public List<Acte> findAll() {
        return JdbcUtil.lister(SELECT + "ORDER BY a.libelle", RowMappers::acte);
    }

    @Override
    public void update(Acte a) {
        JdbcUtil.modifier("UPDATE acte SET libelle = ?, prix = ? WHERE id = ?", a.getLibelle(), a.getPrix(), a.getId());
    }

    @Override
    public void delete(Long id) {
        JdbcUtil.modifier("DELETE FROM acte WHERE id = ?", id);
    }
}
