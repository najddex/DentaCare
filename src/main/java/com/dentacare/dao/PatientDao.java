package com.dentacare.dao;

import com.dentacare.model.Patient;

import java.util.List;

public interface PatientDao extends GenericDao<Patient, Long> {

    /** Recherche par nom, prénom, téléphone ou numéro de dossier (patients non archivés). */
    List<Patient> rechercher(String texte);
}
