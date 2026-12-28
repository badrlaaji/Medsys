package com.hospital.patient.controller;

import com.hospital.patient.dto.ChefServiceRequest;
import com.hospital.patient.dto.EmploiDuTempsRequest;
import com.hospital.patient.model.ChefService;
import com.hospital.patient.model.EmploiDuTemps;
import com.hospital.patient.service.EmploiDuTempsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * EmploiDuTempsController
 *
 * Base URL : /api/chef
 *
 * ── Gestion des chefs de service ──
 *   POST   /api/chef/nommer            → nommer un chef (règle 1 chef/service, 409 si doublon)
 *   DELETE /api/chef/retirer/{service} → retirer le chef d'un service
 *   GET    /api/chef/liste             → liste tous les chefs
 *
 * ── Emploi du temps ──
 *   POST   /api/chef/edt                         → créer un créneau
 *   PUT    /api/chef/edt/{id}                    → modifier un créneau
 *   DELETE /api/chef/edt/{id}?chefId=X           → supprimer un créneau
 *   GET    /api/chef/edt/service/{serviceId}      → planning complet d'un service
 *   GET    /api/chef/edt/personnel/{personnelId}  → planning d'un personnel
 *   GET    /api/chef/edt/chef/{chefId}            → tout ce qu'un chef a planifié
 *
 * Note : l'ID du chef est passé en header X-Chef-Id pour simplifier
 *        (pas de Spring Security configuré dans ce micro-service).
 */
@RestController
@RequestMapping("/api/chef")
@CrossOrigin(origins = "http://localhost:5173")
public class EmploiDuTempsController {

    @Autowired
    private EmploiDuTempsService service;

    // ═══════════════════════════════════════════════════════
    //  GESTION DES CHEFS DE SERVICE
    // ═══════════════════════════════════════════════════════

    /**
     * Nommer un personnel chef d'un service.
     * 409 CONFLICT si le service a déjà un chef différent.
     */
    @PostMapping("/nommer")
    public ResponseEntity<ChefService> nommerChef(@RequestBody ChefServiceRequest req) {
        return ResponseEntity.ok(service.nommerChef(req));
    }

    /**
     * Retirer le chef d'un service (libère le poste).
     */
    @DeleteMapping("/retirer/{serviceId}")
    public ResponseEntity<String> retirerChef(@PathVariable String serviceId) {
        service.retirerChef(serviceId);
        return ResponseEntity.ok("Chef du service '" + serviceId + "' retiré avec succès.");
    }

    /**
     * Liste tous les chefs de service.
     */
    @GetMapping("/liste")
    public ResponseEntity<List<ChefService>> listeChefs() {
        return ResponseEntity.ok(service.tousLesChefs());
    }

    // ═══════════════════════════════════════════════════════
    //  EMPLOI DU TEMPS
    // ═══════════════════════════════════════════════════════

    /**
     * Créer un créneau dans l'emploi du temps.
     * Le chef doit envoyer son ID dans le header X-Chef-Id.
     */
    @PostMapping("/edt")
    public ResponseEntity<EmploiDuTemps> creerCreneau(
            @RequestBody EmploiDuTempsRequest req,
            @RequestHeader("X-Chef-Id") Long chefId) {
        return ResponseEntity.ok(service.creerCreneau(req, chefId));
    }

    /**
     * Modifier un créneau existant.
     */
    @PutMapping("/edt/{id}")
    public ResponseEntity<EmploiDuTemps> modifierCreneau(
            @PathVariable Long id,
            @RequestBody EmploiDuTempsRequest req,
            @RequestHeader("X-Chef-Id") Long chefId) {
        return ResponseEntity.ok(service.mettreAJour(id, req, chefId));
    }

    /**
     * Supprimer un créneau.
     */
    @DeleteMapping("/edt/{id}")
    public ResponseEntity<String> supprimerCreneau(
            @PathVariable Long id,
            @RequestHeader("X-Chef-Id") Long chefId) {
        service.supprimerCreneau(id, chefId);
        return ResponseEntity.ok("Créneau " + id + " supprimé.");
    }

    /**
     * Planning complet d'un service (vue chef de service).
     */
    @GetMapping("/edt/service/{serviceId}")
    public ResponseEntity<List<EmploiDuTemps>> planningService(@PathVariable String serviceId) {
        return ResponseEntity.ok(service.getParService(serviceId));
    }

    /**
     * Planning d'un personnel (vue "Mon emploi du temps").
     */
    @GetMapping("/edt/personnel/{personnelId}")
    public ResponseEntity<List<EmploiDuTemps>> planningPersonnel(@PathVariable Long personnelId) {
        return ResponseEntity.ok(service.getParPersonnel(personnelId));
    }

    /**
     * Tout ce qu'un chef a planifié.
     */
    @GetMapping("/edt/chef/{chefId}")
    public ResponseEntity<List<EmploiDuTemps>> planningChef(@PathVariable Long chefId) {
        return ResponseEntity.ok(service.getParChef(chefId));
    }
}
