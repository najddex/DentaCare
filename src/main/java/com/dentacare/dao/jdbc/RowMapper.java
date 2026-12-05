package com.dentacare.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;

/** Transforme la ligne courante d'un ResultSet en objet métier (ORM manuel, voir {@link RowMappers}). */
@FunctionalInterface
public interface RowMapper<T> {
    T map(ResultSet rs) throws SQLException;
}
