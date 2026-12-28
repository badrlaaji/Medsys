package com.hospital.auth.config;

import com.hospital.auth.entity.UserAccount;
import com.hospital.auth.enums.Role;
import com.hospital.auth.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crée les comptes par défaut au démarrage si absents.
 *
 * Mot de passe unifié pour TOUS les comptes de test : Admin1234!
 *
 * PERSONNEL HOSPITALIER — connexion sur /login/personnel :
 *   admin@medsys.ma          (ADMIN)
 *   directeur@medsys.ma      (DIRECTEUR)
 *   medecin@medsys.ma        (MEDECIN)
 *   medecin2@medsys.ma       (MEDECIN — 2e médecin)
 *   secretaire@medsys.ma     (SECRETARY — assignée au médecin 1)
 *   chef@medsys.ma           (CHEF_SERVICE — chef du service Cardiologie)
 *   infirmier@medsys.ma      (INFIRMIER)
 *   aidesoignant@medsys.ma   (AIDE_SOIGNANT)
 *   brancardier@medsys.ma    (BRANCARDIER)
 *
 * Chaque compte du personnel porte un personnelId : c'est lui que
 * ms-patient-personnel utilise (médecins_ref, emploi du temps, tâches, transport).
 *
 * ESPACE PATIENT — connexion sur /patient :
 *   patient@medsys.ma        (PATIENT — patientId=1)
 *   patient2@medsys.ma       (PATIENT — patientId=2)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserAccountRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    // Mot de passe unifié
    private static final String DEFAULT_PASSWORD = "Admin1234!";
    private static final String SERVICE_CARDIO = "CARDIO";

    @Override
    public void run(ApplicationArguments args) {
        // Comptes administration
        createIfNotExists("admin@medsys.ma",     "Alaoui",    "Nabil",  Role.ADMIN,     "ADMIN001", null, null, null, null);
        createIfNotExists("directeur@medsys.ma", "Berrada",   "Leila",   Role.DIRECTEUR, "DIR001",  null, null, null, null);

        // Médecins : personnelId = id dans medecins_ref (voir DataInitializer de ms-patient-personnel)
        UserAccount med1 = createIfNotExists("medecin@medsys.ma", "Dupont", "Jean", Role.MEDECIN, "MED001", null, null, 1L, SERVICE_CARDIO);
        createIfNotExists("medecin2@medsys.ma", "Martin",  "Sophie", Role.MEDECIN,      "MED002", null, null, 2L, SERVICE_CARDIO);
        createIfNotExists("chef@medsys.ma",     "Bennani", "Sara",   Role.CHEF_SERVICE, "MED003", null, null, 3L, SERVICE_CARDIO);

        // Secrétaire — assignée au médecin 1
        Long medecinAssigneId = med1 != null ? med1.getId() : null;
        createIfNotExists("secretaire@medsys.ma", "Alami", "Fatima", Role.SECRETARY, "SEC001", medecinAssigneId, null, 4L, SERVICE_CARDIO);

        // Personnel paramédical
        createIfNotExists("infirmier@medsys.ma",    "Benali",  "Youssef", Role.INFIRMIER,     "INF001", null, null, 5L, SERVICE_CARDIO);
        createIfNotExists("aidesoignant@medsys.ma", "Chraibi", "Aicha",   Role.AIDE_SOIGNANT, "AID001", null, null, 6L, SERVICE_CARDIO);
        createIfNotExists("brancardier@medsys.ma",  "Fassi",   "Omar",    Role.BRANCARDIER,   "BRA001", null, null, 7L, null);

        // Comptes patients de test — patientId correspondant à l'ID dans ms-patient-personnel
        createIfNotExists("patient@medsys.ma",  "Benali",    "Karim", Role.PATIENT, "PAT001", null, 1L, null, null);
        createIfNotExists("patient2@medsys.ma", "El Amrani", "Nadia", Role.PATIENT, "PAT002", null, 2L, null, null);
    }

    private UserAccount createIfNotExists(String email, String nom, String prenom,
                                          Role role, String cin,
                                          Long medecinAssigneId, Long patientId,
                                          Long personnelId, String serviceId) {
        if (userRepo.existsByEmail(email)) {
            // Mettre à jour le patientId si manquant pour les patients existants
            UserAccount existing = userRepo.findByEmail(email).orElse(null);
            if (existing != null && patientId != null && existing.getPatientId() == null) {
                existing.setPatientId(patientId);
                userRepo.save(existing);
                log.info("[INIT] PatientId mis à jour pour {} : patientId={}", email, patientId);
            }
            // Comptes créés par une version antérieure : personnelId manquant
            if (existing != null && personnelId != null && existing.getPersonnelId() == null) {
                existing.setPersonnelId(personnelId);
                userRepo.save(existing);
                log.info("[INIT] PersonnelId mis à jour pour {} : personnelId={}", email, personnelId);
            }
            return existing;
        }

        UserAccount user = UserAccount.builder()
                .email(email)
                .password(passwordEncoder.encode(DEFAULT_PASSWORD))
                .nom(nom)
                .prenom(prenom)
                .cin(cin)
                .role(role)
                .enabled(true)
                .emailVerified(true)
                .failedLoginAttempts(0)
                .medecinAssigneId(medecinAssigneId)
                .patientId(patientId)
                .personnelId(personnelId)
                .serviceId(serviceId)
                .build();

        UserAccount saved = userRepo.save(user);
        log.info("[INIT] Compte {} créé : {} (id={}, patientId={})", role, email, saved.getId(), patientId);
        return saved;
    }
}
