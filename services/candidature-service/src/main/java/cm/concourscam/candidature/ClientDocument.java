package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.Piece;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Lit les pièces chez document-service, avec le jeton de l'utilisateur. */
@Component
class ClientDocument {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PieceDistante(UUID candidatureId, UUID id, String type, String nomFichier, String typeMime,
                         long taille, OffsetDateTime dateAjout) {}

    private final RestClient http;

    ClientDocument(@Value("${candidature.document-service-url:http://localhost:8088}") String url) {
        var fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(3000);
        fabrique.setReadTimeout(5000);
        this.http = RestClient.builder().baseUrl(url).requestFactory(fabrique).build();
    }

    Map<UUID, List<Piece>> pieces(List<UUID> ids) {
        Map<UUID, List<Piece>> resultat = new HashMap<>();
        for (int i = 0; i < ids.size(); i += 100) {
            for (PieceDistante p : lot(ids.subList(i, Math.min(i + 100, ids.size())))) {
                resultat.computeIfAbsent(p.candidatureId(), k -> new ArrayList<>()).add(new Piece(p.id(), p.type(),
                        p.nomFichier(), p.typeMime(), p.taille(), Referentiels.cm(p.dateAjout())));
            }
        }
        return resultat;
    }

    private List<PieceDistante> lot(List<UUID> ids) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new IllegalStateException("Aucun jeton à transmettre à document-service");
        }
        try {
            return http.get()
                    .uri(u -> u.path("/api/documents/pieces").queryParam("candidatureId", ids.toArray()).build())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue())
                    .retrieve().body(new ParameterizedTypeReference<List<PieceDistante>>() {});
        } catch (RestClientException e) {
            throw ApiException.indisponible("SERVICE_INDISPONIBLE",
                    "Le service des documents ne répond pas. Réessayez dans un instant.");
        }
    }
}
