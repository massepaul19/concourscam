package cm.concourscam.centre;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Événements Kafka de centre-service. Schémas : contracts/events/. */
@Component
public class EvenementsCentre {

    private final JdbcClient jdbc;
    private final ObjectMapper json = new ObjectMapper();

    EvenementsCentre(JdbcClient jdbc) { this.jdbc = jdbc; }

    /**
     * TODO 6 (moyen) : écouter dossier.valide (groupe de consommateurs : centre-service).
     * Mémoriser candidatureId, numero, candidatId, concoursId et centreId.
     * Ajouter spring.kafka.bootstrap-servers (localhost:9092) dans application.yml.
     * Ne pas traiter deux fois le même eventId.
     */
    @KafkaListener(topics = "dossier.valide", groupId = "centre-service",
            autoStartup = "${kafka.actif:false}", properties = "auto.offset.reset=earliest")
    public void dossierValide(String message) throws Exception {
        JsonNode d = json.readTree(message).path("data");
        if (d.path("centreId").isMissingNode() || d.path("centreId").isNull()) {
            org.slf4j.LoggerFactory.getLogger(EvenementsCentre.class)
                    .warn("dossier.valide ignoré (aucun centre) : {}", d.path("numero").asText());
            return;
        }
        // Idempotent : la clé primaire candidature_id ignore un message reçu deux fois.
        jdbc.sql("INSERT INTO candidat_valide(candidature_id, concours_id, candidat_id, numero, centre_id) "
                        + "VALUES (:a, :b, :c, :d, :e) ON CONFLICT DO NOTHING")
                .param("a", UUID.fromString(d.path("candidatureId").asText()))
                .param("b", UUID.fromString(d.path("concoursId").asText()))
                .param("c", UUID.fromString(d.path("candidatId").asText()))
                .param("d", d.path("numero").asText())
                .param("e", UUID.fromString(d.path("centreId").asText()))
                .update();
    }

    /**
     * TODO 8 (moyen) : publier candidat.affecte pour chaque candidat placé (clé du message : candidatureId).
     * Champs : voir contracts/events/candidat.affecte.json (centre, salle, numeroPlace, dateEpreuve).
     */
    public void candidatAffecte(Object affectation) {
        throw new UnsupportedOperationException("TODO 8");
    }
}
