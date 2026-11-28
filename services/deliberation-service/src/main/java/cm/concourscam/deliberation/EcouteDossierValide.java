package cm.concourscam.deliberation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Écoute dossier.valide : mémorise numéro, concours et filière (contracts/events/dossier.valide.json). */
@Component
class EcouteDossierValide {

    private static final Logger LOG = LoggerFactory.getLogger(EcouteDossierValide.class);

    private final JdbcClient jdbc;
    private final ObjectMapper json = new ObjectMapper();

    EcouteDossierValide(JdbcClient jdbc) { this.jdbc = jdbc; }

    @KafkaListener(topics = "dossier.valide", groupId = "deliberation-service",
            autoStartup = "${kafka.actif:false}", properties = "auto.offset.reset=earliest")
    void dossierValide(String message) throws Exception {
        JsonNode d = json.readTree(message).path("data");
        if (d.path("filiereId").isMissingNode() || d.path("filiereId").isNull()) {
            LOG.warn("dossier.valide ignoré (aucune filière) : {}", d.path("numero").asText());
            return;
        }
        // Idempotent : la clé primaire numero_candidature ignore un message reçu deux fois.
        jdbc.sql("INSERT INTO candidature_connue(numero_candidature, concours_id, filiere_id) "
                        + "VALUES (:n, :c, :f) ON CONFLICT DO NOTHING")
                .param("n", d.path("numero").asText())
                .param("c", UUID.fromString(d.path("concoursId").asText()))
                .param("f", UUID.fromString(d.path("filiereId").asText()))
                .update();
    }
}
