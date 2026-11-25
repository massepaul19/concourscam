package cm.concourscam.concours;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/** Sécurité : jetons Keycloak. Lecture publique ; écriture réservée aux utilisateurs connectés (rôle vérifié dans les contrôleurs). */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(convertisseur()))
                        .authenticationEntryPoint((req, res, e) -> {
                            res.setHeader("WWW-Authenticate", "Bearer");
                            ecrire(req, res, 401, "NON_AUTHENTIFIE", "Non authentifié",
                                    "Un jeton valide est obligatoire pour cette action.");
                        })
                        .accessDeniedHandler((req, res, e) -> ecrire(req, res, 403, "ACCES_REFUSE",
                                "Accès refusé", "Le rôle ne permet pas cette action.")))
                .build();
    }

    /** Les clés de Keycloak sont téléchargées au premier jeton reçu, pas au démarrage. */
    @Bean
    JwtDecoder jwtDecoder(@Value("${concours.jwk-set-uri:http://localhost:8180/realms/concourscam/protocol/openid-connect/certs}") String uri) {
        return NimbusJwtDecoder.withJwkSetUri(uri).build();
    }

    /** Les rôles de Keycloak sont dans realm_access.roles ; Spring les attend sous la forme ROLE_xxx. */
    private static JwtAuthenticationConverter convertisseur() {
        JwtAuthenticationConverter c = new JwtAuthenticationConverter();
        c.setJwtGrantedAuthoritiesConverter(jwt -> {
            Object acces = jwt.getClaim("realm_access");
            if (acces instanceof Map<?, ?> m && m.get("roles") instanceof Collection<?> roles) {
                return roles.stream().map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r)).toList();
            }
            return List.<GrantedAuthority>of();
        });
        return c;
    }

    private static void ecrire(HttpServletRequest req, HttpServletResponse res, int status, String code,
                               String title, String detail) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        new ObjectMapper().writeValue(res.getOutputStream(), new Erreur("about:blank", title, status, detail,
                req.getRequestURI(), code, UUID.randomUUID().toString(),
                OffsetDateTime.now(ZoneOffset.ofHours(1)).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME), null));
    }
}
