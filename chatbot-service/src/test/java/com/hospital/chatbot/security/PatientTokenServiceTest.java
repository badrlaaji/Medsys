package com.hospital.chatbot.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PatientTokenServiceTest {

    private static final String SECRET = "x".repeat(64);
    private final PatientTokenService service = new PatientTokenService(SECRET);

    private String bearer(String secret, Map<String, Object> claims) {
        return "Bearer " + Jwts.builder().claims(claims)
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    private int refus(String authorization) {
        return assertThrows(ResponseStatusException.class, () -> service.patientId(authorization))
                .getStatusCode().value();
    }

    @Test
    void lePatientEstIdentifieParSonToken() {
        assertEquals(7L, service.patientId(bearer(SECRET, Map.of("role", "PATIENT", "patientId", 7))));
    }

    @Test
    void sansTokenOuAvecUnTokenFalsifieLAccesEstRefuse() {
        assertEquals(401, refus(null));
        assertEquals(401, refus(bearer("y".repeat(64), Map.of("role", "PATIENT", "patientId", 7))));
    }

    @Test
    void lePersonnelNePeutPasInterrogerLAssistantDuPatient() {
        assertEquals(403, refus(bearer(SECRET, Map.of("role", "MEDECIN"))));
    }
}
