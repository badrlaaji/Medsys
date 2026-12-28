package com.hospital.appointment.config;

import com.hospital.appointment.entity.*;
import com.hospital.appointment.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Crée les services, les médecins de démonstration et leurs créneaux.
 *
 * Sans ces données, le parcours « Nouveau rendez-vous » n'a rien à proposer. Les emails sont
 * ceux des comptes créés par ms-auth. Désactivable avec app.demo-data=false.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements ApplicationRunner {

    private static final int SEMAINES = 4;

    private final UserRepository userRepository;
    private final MedicalServiceRepository serviceRepository;
    private final DoctorServiceRepository doctorServiceRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Override
    public void run(ApplicationArguments args) {
        MedicalService cardio = service("Cardiologie", "Suivi du coeur et de la tension");
        MedicalService generale = service("Médecine générale", "Consultation de premier recours");
        MedicalService bilan = service("Bilan sanguin", "Prélèvement et analyses");
        MedicalService radio = service("Radiographie", "Imagerie standard");

        medecin("medecin@medsys.ma", "Jean Dupont", cardio, LocalTime.of(9, 0));
        medecin("medecin2@medsys.ma", "Sophie Martin", generale, LocalTime.of(9, 0));
        medecin("chef@medsys.ma", "Sara Bennani", cardio, LocalTime.of(14, 0));

        creneauxService(bilan, LocalTime.of(8, 0));
        creneauxService(radio, LocalTime.of(10, 0));
    }

    private MedicalService service(String nom, String description) {
        return serviceRepository.findByName(nom).orElseGet(() ->
                serviceRepository.save(MedicalService.builder().name(nom).description(description).build()));
    }

    private void medecin(String email, String nom, MedicalService service, LocalTime debut) {
        User medecin = userRepository.findByEmail(email).orElseGet(() ->
                userRepository.save(User.builder().email(email).fullName(nom)
                        .role(UserRole.Doctor).isRegistered(true).build()));
        if (doctorServiceRepository.findByDoctorId(medecin.getId()).isEmpty()) {
            doctorServiceRepository.save(DoctorService.builder()
                    .doctorId(medecin.getId()).serviceId(service.getId()).build());
        }
        if (!timeSlotRepository.existsByDoctorIdAndStartTimeAfter(medecin.getId(), LocalDateTime.now())) {
            ouvrir(medecin.getId(), null, debut);
        }
    }

    private void creneauxService(MedicalService service, LocalTime debut) {
        if (!timeSlotRepository.existsByServiceIdAndStartTimeAfter(service.getId(), LocalDateTime.now())) {
            ouvrir(null, service.getId(), debut);
        }
    }

    /** Six créneaux de 30 minutes par jour ouvré, à partir de demain. */
    private void ouvrir(Integer doctorId, Integer serviceId, LocalTime debut) {
        List<TimeSlot> slots = new ArrayList<>();
        LocalDate fin = LocalDate.now().plusWeeks(SEMAINES);
        for (LocalDate jour = LocalDate.now().plusDays(1); jour.isBefore(fin); jour = jour.plusDays(1)) {
            if (jour.getDayOfWeek() == DayOfWeek.SATURDAY || jour.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            for (int i = 0; i < 6; i++) {
                LocalDateTime start = jour.atTime(debut).plusMinutes(30L * i);
                slots.add(TimeSlot.builder().doctorId(doctorId).serviceId(serviceId)
                        .startTime(start).endTime(start.plusMinutes(30)).build());
            }
        }
        timeSlotRepository.saveAll(slots);
        log.info("[INIT] {} créneaux ouverts (médecin={}, service={})", slots.size(), doctorId, serviceId);
    }
}
