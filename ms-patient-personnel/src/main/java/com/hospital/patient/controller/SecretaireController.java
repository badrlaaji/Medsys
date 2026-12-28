package com.hospital.patient.controller;

import com.hospital.patient.dto.BlockedSlotDTO;
import com.hospital.patient.dto.CreateBlockedSlotRequest;
import com.hospital.patient.security.JwtService;
import com.hospital.patient.service.BlockedSlotService;
import com.hospital.patient.service.RdvProxyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/secretaire")
@RequiredArgsConstructor
public class SecretaireController {

    private final BlockedSlotService blockedSlotService;
    private final JwtService jwtService;
    private final RdvProxyService rdvProxyService;

    /** Médecin dont on gère l'agenda : soi-même pour un médecin, le médecin assigné pour une secrétaire. */
    private record MedecinCible(Long id, String email, String nom) {}

    private MedecinCible medecinCible(String token) {
        String role = jwtService.extractRole(token);
        if ("SECRETARY".equals(role)) {
            Long id = jwtService.extractMedecinAssigneId(token);
            return id == null ? null : new MedecinCible(id,
                    jwtService.extractMedecinAssigneEmail(token), jwtService.extractMedecinAssigneNom(token));
        }
        Long id = jwtService.extractPersonnelId(token);
        return id == null ? null : new MedecinCible(id,
                jwtService.extractCin(token), "Dr. " + jwtService.extractNom(token));
    }

    private boolean gereUnAgenda(String token) {
        return List.of("SECRETARY", "MEDECIN", "CHEF_SERVICE").contains(jwtService.extractRole(token));
    }

    // ─── Bloquer un créneau pour le médecin assigné ───────────────────────────

    @PostMapping("/slots/bloquer")
    public ResponseEntity<?> bloquerCreneau(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(required = false) String doctorName,
            @Valid @RequestBody CreateBlockedSlotRequest req) {

        String token = authHeader.substring(7);
        if (!gereUnAgenda(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Accès réservé aux secrétaires médicales et aux médecins"));
        }

        Long secretaireId = jwtService.extractUserId(token);
        String secretaireNom = jwtService.extractNom(token);
        MedecinCible medecin = medecinCible(token);

        if (medecin == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Aucun médecin assigné à ce compte secrétaire. Contactez l'administrateur."));
        }

        try {
            BlockedSlotDTO dto = blockedSlotService.bloquer(
                    secretaireId, secretaireNom, medecin.id(),
                    doctorName != null ? doctorName : medecin.nom(),
                    req);
            // Les patients réservent sur appointment-service : le blocage doit y être répercuté
            rdvProxyService.synchroniserBlocage(medecin.email(), dto, true);
            return ResponseEntity.status(HttpStatus.CREATED).body(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // ─── Lister les créneaux bloqués du médecin assigné ──────────────────────

    @GetMapping("/slots")
    public ResponseEntity<?> listerCreneaux(
            @RequestHeader("Authorization") String authHeader) {

        String token = authHeader.substring(7);
        if (!gereUnAgenda(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Accès réservé aux secrétaires médicales et aux médecins"));
        }

        MedecinCible medecin = medecinCible(token);
        if (medecin == null) {
            return ResponseEntity.ok(List.of());
        }

        List<BlockedSlotDTO> slots = blockedSlotService.getSlotsForDoctor(medecin.id());
        return ResponseEntity.ok(slots);
    }

    // ─── Lister les créneaux de la semaine du médecin assigné ────────────────

    @GetMapping("/slots/semaine")
    public ResponseEntity<?> listerCreneauxSemaine(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(required = false) String dateDebut) {

        String token = authHeader.substring(7);
        if (!gereUnAgenda(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Accès réservé aux secrétaires médicales et aux médecins"));
        }

        MedecinCible medecin = medecinCible(token);
        if (medecin == null) return ResponseEntity.ok(List.of());

        LocalDate weekStart = dateDebut != null
                ? LocalDate.parse(dateDebut)
                : LocalDate.now().with(java.time.DayOfWeek.MONDAY);

        return ResponseEntity.ok(blockedSlotService.getSlotsForDoctorAndWeek(medecin.id(), weekStart));
    }

    // ─── Supprimer / désactiver un créneau bloqué ────────────────────────────

    @DeleteMapping("/slots/{id}")
    public ResponseEntity<?> supprimerCreneau(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id) {

        String token = authHeader.substring(7);
        if (!gereUnAgenda(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Accès réservé aux secrétaires médicales et aux médecins"));
        }

        Long secretaireId = jwtService.extractUserId(token);
        try {
            BlockedSlotDTO dto = blockedSlotService.getSlot(id);
            blockedSlotService.supprimer(id, secretaireId);
            MedecinCible medecin = medecinCible(token);
            if (medecin != null) rdvProxyService.synchroniserBlocage(medecin.email(), dto, false);
            return ResponseEntity.ok(Map.of("message", "Créneau débloqué avec succès"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // ─── Infos secrétaire (médecin assigné) ──────────────────────────────────

    @GetMapping("/info")
    public ResponseEntity<?> getInfo(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        if (!"SECRETARY".equals(jwtService.extractRole(token))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Accès réservé aux secrétaires médicales"));
        }
        Long medecinId = jwtService.extractMedecinAssigneId(token);
        return ResponseEntity.ok(Map.of(
                "secretaireId", jwtService.extractUserId(token),
                "secretaireNom", jwtService.extractNom(token),
                "medecinAssigneId", medecinId != null ? medecinId : 0,
                "medecinAssigneNom", medecinId != null ? jwtService.extractMedecinAssigneNom(token) : "",
                "medecinAssigneEmail", medecinId != null ? jwtService.extractMedecinAssigneEmail(token) : ""
        ));
    }
}
