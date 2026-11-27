package cm.concourscam.candidature;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Appelle centre-service (route publique) pour savoir quels centres sont ouverts pour un concours. */
@Component
class ClientCentre {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CentreDistant(UUID id) {}

    private final RestClient http;

    ClientCentre(@Value("${candidature.centre-service-url:http://localhost:8087}") String url) {
        var fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(3000);
        fabrique.setReadTimeout(5000);
        this.http = RestClient.builder().baseUrl(url).requestFactory(fabrique).build();
    }

    /** 503 si centre-service ne répond pas : on ne devine pas, on refuse. */
    boolean ouvert(UUID concoursId, UUID centreId) {
        try {
            List<CentreDistant> liste = http.get().uri("/api/centres?concoursId={c}", concoursId)
                    .retrieve().body(new ParameterizedTypeReference<List<CentreDistant>>() {});
            return liste != null && liste.stream().anyMatch(c -> centreId.equals(c.id()));
        } catch (RestClientException e) {
            throw ApiException.indisponible("SERVICE_INDISPONIBLE",
                    "Le service des centres ne répond pas. Réessayez dans un instant.");
        }
    }
}
