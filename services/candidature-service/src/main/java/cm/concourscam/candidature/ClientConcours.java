package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.ConcoursDistant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Appelle concours-service (route publique) pour lire un concours, ses règles et ses filières. */
@Component
class ClientConcours {

    private final RestClient http;

    ClientConcours(@Value("${candidature.concours-service-url:http://localhost:8081}") String url) {
        var fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(3000);
        fabrique.setReadTimeout(5000);
        this.http = RestClient.builder().baseUrl(url).requestFactory(fabrique).build();
    }

    /** 404 si le concours n'existe pas ou n'est pas visible (brouillon) ; 503 si concours-service ne répond pas. */
    ConcoursDistant obtenir(UUID id) {
        try {
            ConcoursDistant c = http.get().uri("/api/concours/{id}", id).retrieve().body(ConcoursDistant.class);
            if (c == null) throw ApiException.introuvable("Concours introuvable.");
            return c;
        } catch (HttpClientErrorException.NotFound e) {
            throw ApiException.introuvable("Concours introuvable.");
        } catch (RestClientException e) {
            throw ApiException.indisponible("SERVICE_INDISPONIBLE",
                    "Le service des concours ne répond pas. Réessayez dans un instant.");
        }
    }
}
