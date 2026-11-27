package cm.concourscam.notification;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Événement Kafka déjà traité. Évite d'envoyer deux fois le même message si Kafka le livre deux fois. */
@Document("evenements_traites")
public record EvenementTraite(@Id String eventId, String type, Instant traiteLe) {
}
