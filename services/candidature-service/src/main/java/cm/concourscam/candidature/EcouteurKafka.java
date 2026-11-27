package cm.concourscam.candidature;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Écoute paiement.confirme (publié par paiement-service) et passe le dossier de SOUMISE à PAYEE.
 * Désactivé par défaut (kafka.actif=false) : aucun fil ni connexion. Boucle écrite à la main car
 * l'autoconfiguration Kafka est exclue dans application.yml.
 * Limite connue : un message dont le traitement échoue est journalisé puis ignoré (pas de rejeu).
 */
@Component
class EcouteurKafka {

    private static final Logger LOG = LoggerFactory.getLogger(EcouteurKafka.class);

    private final boolean actif;
    private final String serveurs;
    private final Depot depot;
    private final ObjectMapper json = new ObjectMapper();
    private volatile boolean marche = true;
    private volatile KafkaConsumer<String, String> consommateur;

    EcouteurKafka(@Value("${kafka.actif:false}") boolean actif,
                  @Value("${spring.kafka.bootstrap-servers:localhost:9092}") String serveurs,
                  Depot depot) {
        this.actif = actif;
        this.serveurs = serveurs;
        this.depot = depot;
    }

    @PostConstruct
    void demarrer() {
        if (!actif) return;
        Thread fil = new Thread(this::boucle, "kafka-candidature");
        fil.setDaemon(true);
        fil.start();
    }

    private void boucle() {
        try (KafkaConsumer<String, String> c = new KafkaConsumer<>(Map.<String, Object>of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs,
                ConsumerConfig.GROUP_ID_CONFIG, "candidature-service",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, true))) {
            consommateur = c;
            c.subscribe(List.of("paiement.confirme"));
            while (marche) {
                for (ConsumerRecord<String, String> r : c.poll(Duration.ofSeconds(1))) traiter(r.value());
            }
        } catch (WakeupException e) {
            LOG.info("Écoute Kafka arrêtée.");
        } catch (Exception e) {
            LOG.error("Écoute de paiement.confirme interrompue : {}", e.toString());
        }
    }

    private void traiter(String message) {
        try {
            JsonNode d = json.readTree(message).path("data");
            UUID id = UUID.fromString(d.path("candidatureId").asText());
            int n = depot.marquerPayee(id);
            LOG.info("paiement.confirme {} : {}", id, n == 1 ? "dossier passé à PAYEE" : "aucun changement");
        } catch (Exception e) {
            LOG.warn("paiement.confirme ignoré : {}", e.toString());
        }
    }

    @PreDestroy
    void arreter() {
        marche = false;
        if (consommateur != null) consommateur.wakeup();
    }
}
