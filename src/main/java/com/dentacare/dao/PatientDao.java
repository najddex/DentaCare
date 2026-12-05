package com.dentacare.dao;

import com.dentacare.model.Patient;

import java.util.List;

public interface PatientDao extends GenericDao<Patient, Long> {
    /** Recherche par nom, prénom, téléphone ou numéro de dossier (patients non archivés). */
    List<Patient> rechercher(String texte);

    /** Même recherche, avec ou sans les patients archivés ; texte vide = tous. */
    List<Patient> rechercher(String texte, boolean inclureArchives);
}
