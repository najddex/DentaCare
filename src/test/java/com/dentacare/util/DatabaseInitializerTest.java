package com.dentacare.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseInitializerTest {

    @Test
    void decoupeEnIgnorantCommentairesEtPointsVirgulesDansLesChaines() {
        String script = "-- commentaire d'intro\nCREATE TABLE t (a INT, -- note l'auteur\n b VARCHAR(5));\n"
                + "INSERT INTO t VALUES (1, 'a;b'), (2, 'it''s');\n\n-- fin\n";
        List<String> requetes = DatabaseInitializer.decouper(script);
        assertEquals(2, requetes.size());
        assertTrue(requetes.get(0).startsWith("CREATE TABLE t"));
        assertTrue(requetes.get(1).contains("'a;b'"));
    }
}
