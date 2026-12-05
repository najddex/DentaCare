package com.dentacare.dao;

import com.dentacare.model.RendezVous;

import java.time.LocalDate;
import java.util.List;

public interface RendezVousDao extends GenericDao<RendezVous, Long> {
    List<RendezVous> findByDate(LocalDate date);

    /** Rendez-vous dont la date est dans [debut ; finExclue[, triés par date. */
    List<RendezVous> findEntre(LocalDate debut, LocalDate finExclue);

    List<RendezVous> findByPatient(long patientId);

    /** Vrai si le rendez-vous chevauche un autre rendez-vous (non annulé) du même dentiste. */
    boolean existeConflit(RendezVous rdv);
}
