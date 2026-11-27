package cm.concourscam.deliberation;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** L'utilisateur du jeton : identifiant (sub), rôles Keycloak, établissement (agents), e-mail. */
record Utilisateur(UUID uuid, Set<String> roles, String etablissementId, String email) {

    static Utilisateur courant() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof Jwt jwt)) throw ApiException.nonAuthentifie();
        Set<String> roles = a.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(r -> r.startsWith("ROLE_"))
                .map(r -> r.substring(5))
                .collect(Collectors.toSet());
        return new Utilisateur(UUID.fromString(jwt.getSubject()), roles,
                jwt.getClaimAsString("etablissement_id"), jwt.getClaimAsString("email"));
    }

    boolean estCandidat() { return roles.contains("candidat"); }

    boolean estAgent() { return roles.contains("agent"); }

    void exigerUn(String... requis) {
        for (String r : requis) if (roles.contains(r)) return;
        throw ApiException.refuse("Cette action est réservée aux rôles : " + String.join(", ", requis) + ".");
    }

    void exiger(String role) {
        if (!roles.contains(role)) throw ApiException.refuse("Cette action est réservée au rôle " + role + ".");
    }
}
