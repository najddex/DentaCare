package com.dentacare.service;

import com.dentacare.dao.UtilisateurDao;
import com.dentacare.model.Utilisateur;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Faux DAO en mémoire : permet de tester les services sans base de données. */
class InMemoryUtilisateurDao implements UtilisateurDao {

    private final Map<Long, Utilisateur> donnees = new TreeMap<>();
    private long sequence = 0;

    @Override
    public Utilisateur save(Utilisateur u) {
        u.setId(++sequence);
        donnees.put(u.getId(), u);
        return u;
    }

    @Override
    public Optional<Utilisateur> findById(Long id) {
        return Optional.ofNullable(donnees.get(id));
    }

    @Override
    public Optional<Utilisateur> findByLogin(String login) {
        return donnees.values().stream().filter(u -> u.getLogin().equalsIgnoreCase(login)).findFirst();
    }

    @Override
    public List<Utilisateur> findAll() {
        return new ArrayList<>(donnees.values());
    }

    @Override
    public void update(Utilisateur u) {
        donnees.put(u.getId(), u);
    }

    @Override
    public void delete(Long id) {
        donnees.remove(id);
    }
}
