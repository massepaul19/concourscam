package cm.concourscam.centre;

import org.springframework.stereotype.Component;

/** Événements Kafka de centre-service. Schémas : contracts/events/. */
@Component
public class EvenementsCentre {

    /**
     * TODO 6 (moyen) : écouter dossier.valide (groupe de consommateurs : centre-service).
     * Mémoriser candidatureId, numero, candidatId, concoursId et centreId.
     * Ajouter spring.kafka.bootstrap-servers (localhost:9092) dans application.yml.
     * Ne pas traiter deux fois le même eventId.
     */
    public void dossierValide(String message) {
        throw new UnsupportedOperationException("TODO 6");
    }

    /**
     * TODO 8 (moyen) : publier candidat.affecte pour chaque candidat placé (clé du message : candidatureId).
     * Champs : voir contracts/events/candidat.affecte.json (centre, salle, numeroPlace, dateEpreuve).
     */
    public void candidatAffecte(Object affectation) {
        throw new UnsupportedOperationException("TODO 8");
    }
}
