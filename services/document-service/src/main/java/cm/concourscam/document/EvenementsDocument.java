package cm.concourscam.document;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Écoute candidat.affecte. Inactive tant que kafka.actif=false. */
@Component
public class EvenementsDocument {

    private static final Logger log = LoggerFactory.getLogger(EvenementsDocument.class);

    private final ObjectMapper json;
    private final DepotAffectation depot;

    EvenementsDocument(ObjectMapper json, DepotAffectation depot) {
        this.json = json;
        this.depot = depot;
    }

    @KafkaListener(topics = "candidat.affecte", groupId = "document-service",
            autoStartup = "${kafka.actif:false}", properties = "auto.offset.reset=earliest")
    public void candidatAffecte(String message) {
        try {
            JsonNode d = json.readTree(message).required("data");
            depot.enregistrer(new DepotAffectation.Affectation(
                    UUID.fromString(d.required("candidatureId").asText()),
                    d.required("numero").asText(),
                    UUID.fromString(d.required("candidatId").asText()),
                    UUID.fromString(d.required("concoursId").asText()),
                    d.required("centre").asText(),
                    d.required("salle").asText(),
                    d.required("numeroPlace").asInt(),
                    OffsetDateTime.parse(d.required("dateEpreuve").asText())));
        } catch (Exception e) {
            log.error("Message candidat.affecte ignoré : {}", message, e);
        }
    }
}
