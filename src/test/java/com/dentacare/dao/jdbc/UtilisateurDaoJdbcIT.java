package com.dentacare.dao.jdbc;

import com.dentacare.model.Role;
import com.dentacare.model.Utilisateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test d'intégration : nécessite MySQL démarré avec le schéma installé (sql/schema.sql).
 * Désactivé par défaut ; pour l'exécuter :  mvn test -Dtest=UtilisateurDaoJdbcIT -Ddentacare.it=true
 */
@EnabledIfSystemProperty(named = "dentacare.it", matches = "true")
class UtilisateurDaoJdbcIT {

    private final UtilisateurDaoJdbc dao = new UtilisateurDaoJdbc();

    @Test
    void cycleCompletEnregistrerLireModifierSupprimer() {
        String login = "it." + System.currentTimeMillis();
        Utilisateur u = dao.save(new Utilisateur(login, "hash-test", "Utilisateur Test", Role.SECRETAIRE));
        try {
            assertTrue(u.getId() > 0, "l'identifiant généré est renseigné");

            Utilisateur lu = dao.findByLogin(login).orElseThrow();
            assertEquals("Utilisateur Test", lu.getNomComplet());
            assertEquals(Role.SECRETAIRE, lu.getRole());
            assertTrue(lu.isActif());

            lu.setActif(false);
            lu.setNomComplet("Nom modifié é à ç");
            dao.update(lu);
            Utilisateur modifie = dao.findById(u.getId()).orElseThrow();
            assertFalse(modifie.isActif());
            assertEquals("Nom modifié é à ç", modifie.getNomComplet());

            assertTrue(dao.findAll().stream().anyMatch(x -> x.getId() == u.getId()));
        } finally {
            dao.delete(u.getId());
        }
        assertFalse(dao.findById(u.getId()).isPresent());
    }
}
