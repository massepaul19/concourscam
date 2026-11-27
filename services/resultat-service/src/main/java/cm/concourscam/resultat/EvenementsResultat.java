package cm.concourscam.resultat;

import org.springframework.stereotype.Component;

/** Événements Kafka de resultat-service. Schémas : contracts/events/. */
@Component
public class EvenementsResultat {

    /**
     * TODO 2 (moyen) : écouter deliberation.cloturee (groupe de consommateurs : resultat-service), puis charger
     * les résultats définitifs depuis deliberation-service (route resultats-definitifs de son contrat).
     * Ajouter spring.kafka.bootstrap-servers (localhost:9092) dans application.yml.
     * Ne pas traiter deux fois le même eventId.
     */
    public void deliberationCloturee(String message) {
        throw new UnsupportedOperationException("TODO 2");
    }

    /** TODO 5 : publier resultats.publies (clé du message : concoursId). Schéma : contracts/events/resultats.publies.json. */
    public void resultatsPublies(Object publication) {
        throw new UnsupportedOperationException("TODO 5");
    }
}
