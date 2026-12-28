package com.hospital.patient.repository;

import com.hospital.patient.model.EmploiDuTemps;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EmploiDuTempsRepository extends JpaRepository<EmploiDuTemps, Long> {

    /** Tous les créneaux d'un personnel (vue "Mon emploi du temps") */
    List<EmploiDuTemps> findByPersonnelId(Long personnelId);

    /** Tous les créneaux créés par un chef de service */
    List<EmploiDuTemps> findByChefServiceId(Long chefServiceId);

    /** Tous les créneaux d'un service entier */
    List<EmploiDuTemps> findByServiceId(String serviceId);

    /** Créneaux d'un personnel pour un jour donné */
    List<EmploiDuTemps> findByPersonnelIdAndJourSemaine(Long personnelId, String jourSemaine);
}
