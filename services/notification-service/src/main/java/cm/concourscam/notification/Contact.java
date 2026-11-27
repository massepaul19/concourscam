package cm.concourscam.notification;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Contact d'un candidat pour une candidature, reçu avec l'événement candidature.soumise.
 * L'identifiant est le candidatureId : une candidature, un contact.
 */
@Document("contacts")
public record Contact(
        @Id String candidatureId,
        String numero,
        String candidatId,
        String concoursId,
        String telephone,
        String email) {
}
