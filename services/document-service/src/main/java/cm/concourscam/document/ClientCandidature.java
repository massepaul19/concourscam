package cm.concourscam.document;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Demande à candidature-service, avec le jeton de l'utilisateur, s'il a accès au dossier. */
@Component
class ClientCandidature {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Etablissement(UUID id) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Concours(UUID id, Etablissement etablissement) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Candidat(UUID id, String nom, String prenoms) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Dossier(UUID id, String numero, String statut, Candidat candidat, Concours concours) {}

    private final RestClient http;

    ClientCandidature(@Value("${document.candidature-service-url:http://localhost:8082}") String url) {
        SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(2000);
        fabrique.setReadTimeout(5000);
        this.http = RestClient.builder().baseUrl(url).requestFactory(fabrique).build();
    }

    Dossier lire(UUID id, String autorisation) {
        try {
            return http.get().uri("/api/candidatures/{id}", id)
                    .header(HttpHeaders.AUTHORIZATION, autorisation)
                    .retrieve().body(Dossier.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw ApiException.introuvable("Aucune candidature ne correspond à cet identifiant.");
        } catch (HttpClientErrorException.Forbidden e) {
            throw ApiException.refuse("Vous n'avez pas accès à cette candidature.");
        } catch (HttpClientErrorException.Unauthorized e) {
            throw ApiException.nonAuthentifie();
        } catch (RestClientException e) {
            throw ApiException.indisponible("CANDIDATURE_INDISPONIBLE",
                    "Le service des candidatures ne répond pas. Réessayez dans un instant.");
        }
    }
}
