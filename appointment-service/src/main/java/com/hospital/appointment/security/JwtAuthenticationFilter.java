package com.hospital.appointment.security;

import com.hospital.appointment.entity.User;
import com.hospital.appointment.entity.UserRole;
import com.hospital.appointment.repository.UserRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain) throws ServletException, IOException {

        String token = extractToken(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                if (jwtService.isValid(token)) {
                    Claims claims = jwtService.parseToken(token);
                    String subject = claims.getSubject();
                    UserRole role = mapRole((String) claims.get("role"));

                    if (role != null) {
                        User user = resolveUser(subject, role, claims);
                        if (user != null) {
                            var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
                            var auth = new UsernamePasswordAuthenticationToken(user, null, authorities);
                            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        }
                    }
                }
            } catch (Exception ex) {
                log.debug("JWT invalide : {}", ex.getMessage());
            }
        }

        chain.doFilter(request, response);
    }

    /** Les tokens viennent de ms-auth, dont les rôles n'ont pas les mêmes noms que ceux de ce service. */
    static UserRole mapRole(String role) {
        if (role == null) return null;
        return switch (role) {
            case "PATIENT", "Patient" -> UserRole.Patient;
            case "MEDECIN", "DOCTOR", "CHEF_SERVICE", "Doctor" -> UserRole.Doctor;
            case "SECRETARY", "Secretary" -> UserRole.Secretary;
            default -> null;
        };
    }

    /** Retrouve l'utilisateur ; un compte ms-auth inconnu ici est créé à sa première requête. */
    private User resolveUser(String subject, UserRole role, Claims claims) {
        if (subject.chars().allMatch(Character::isDigit)) {
            return userRepository.findById(Integer.parseInt(subject)).orElse(null);
        }
        User user = userRepository.findByEmail(subject).orElse(null);
        String nom = "%s %s".formatted(claims.getOrDefault("prenom", ""), claims.getOrDefault("nom", "")).trim();
        if (user == null) {
            user = userRepository.save(User.builder()
                    .email(subject)
                    .fullName(nom.isBlank() ? subject : nom)
                    .role(role)
                    .isRegistered(true)
                    .build());
        }
        if (role == UserRole.Secretary) {
            Integer medecinId = Optional.ofNullable((String) claims.get("medecinAssigneEmail"))
                    .flatMap(userRepository::findByEmail).map(User::getId).orElse(null);
            if (!Objects.equals(medecinId, user.getAssignedDoctorId())) {
                user.setAssignedDoctorId(medecinId);
                user = userRepository.save(user);
            }
        }
        return user;
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        String pathInfo = request.getServletPath();
        if (pathInfo != null && pathInfo.startsWith("/hubs")) {
            String paramToken = request.getParameter("access_token");
            if (paramToken != null && !paramToken.isBlank()) return paramToken;
        }
        return null;
    }
}