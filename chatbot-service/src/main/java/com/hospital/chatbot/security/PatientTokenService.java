package com.hospital.chatbot.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

/** Identifie le patient à partir du token ms-auth : il ne peut interroger que son propre dossier. */
@Service
public class PatientTokenService {

    private final String secret;

    public PatientTokenService(@Value("${jwt.secret}") String secret) {
        this.secret = secret;
    }

    public Long patientId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise.");
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                    .build()
                    .parseSignedClaims(authorization.substring(7))
                    .getPayload();
            Long patientId = claims.get("patientId", Long.class);
            if (!"PATIENT".equals(claims.get("role")) || patientId == null) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Assistant réservé aux patients.");
            }
            return patientId;
        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session expirée, reconnectez-vous.");
        }
    }
}
