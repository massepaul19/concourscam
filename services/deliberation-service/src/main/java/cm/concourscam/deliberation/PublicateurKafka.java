package cm.concourscam.deliberation;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Publie les événements (contracts/events/). Désactivé par défaut (kafka.actif=false) : aucune connexion n'est
 * tentée. Pour activer : KAFKA_ACTIF=true et SPRING_KAFKA_BOOTSTRAP_SERVERS=localhost:9092.
 * Un échec de publication est journalisé et n'annule jamais la décision déjà enregistrée en base.
 */
@Component
class PublicateurKafka {

    private static final Logger LOG = LoggerFactory.getLogger(PublicateurKafka.class);

    private final boolean actif;
    private final String serveurs;
    private final ObjectMapper json = new ObjectMapper();
    private volatile KafkaProducer<String, String> producteur;

    PublicateurKafka(@Value("${kafka.actif:false}") boolean actif,
                     @Value("${spring.kafka.bootstrap-servers:localhost:9092}") String serveurs) {
        this.actif = actif;
        this.serveurs = serveurs;
    }

    /** Paires nom, valeur. Les UUID et les dates deviennent du texte ; les nombres restent des nombres. */
    static Map<String, Object> donnees(Object... paires) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < paires.length; i += 2) {
            Object v = paires[i + 1];
            boolean simple = v == null || v instanceof Number || v instanceof Boolean || v instanceof String;
            m.put((String) paires[i], simple ? v : v.toString());
        }
        return m;
    }

    void publier(String sujet, String cle, Map<String, Object> data) {
        if (!actif) {
            LOG.debug("Kafka désactivé : {} non publié", sujet);
            return;
        }
        try {
            String message = json.writeValueAsString(Map.of(
                    "eventId", UUID.randomUUID().toString(), "type", sujet, "version", 1,
                    "occurredAt", OffsetDateTime.now().toString(), "data", data));
            producteur().send(new ProducerRecord<>(sujet, cle, message), (meta, e) -> {
                if (e != null) LOG.warn("Publication de {} échouée : {}", sujet, e.toString());
            });
        } catch (Exception e) {
            LOG.warn("Publication de {} impossible : {}", sujet, e.toString());
        }
    }

    private KafkaProducer<String, String> producteur() {
        if (producteur == null) {
            synchronized (this) {
                if (producteur == null) {
                    producteur = new KafkaProducer<>(Map.<String, Object>of(
                            ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs,
                            ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                            ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                            ProducerConfig.ACKS_CONFIG, "all",
                            ProducerConfig.MAX_BLOCK_MS_CONFIG, 3000));
                }
            }
        }
        return producteur;
    }

    @PreDestroy
    void fermer() {
        if (producteur != null) producteur.close(Duration.ofSeconds(2));
    }
}
