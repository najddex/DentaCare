package com.dentacare.dao;

import java.util.List;
import java.util.Optional;

/**
 * Contrat CRUD commun à tous les DAO. Les services ne connaissent que ces interfaces :
 * l'implémentation JDBC peut être remplacée (ou simulée dans les tests).
 *
 * @param <T>  type de l'entité
 * @param <ID> type de son identifiant
 */
public interface GenericDao<T, ID> {

    /** Insère l'entité et la retourne avec son identifiant généré. */
    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    void update(T entity);

    void delete(ID id);
}
