package com.hospital.appointment.security;

import com.hospital.appointment.entity.UserRole;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtAuthenticationFilterTest {

    @ParameterizedTest
    @CsvSource({"PATIENT,Patient", "MEDECIN,Doctor", "CHEF_SERVICE,Doctor", "SECRETARY,Secretary", "INFIRMIER,", "ADMIN,"})
    void lesRolesDeMsAuthSontTraduits(String roleMsAuth, UserRole attendu) {
        assertEquals(attendu, JwtAuthenticationFilter.mapRole(roleMsAuth));
    }
}
