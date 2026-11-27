package cm.concourscam.paiement;

import org.springframework.stereotype.Component;

/**
 * Ce que paiement-service échange avec Kafka. Les formats sont dans contracts/events/ :
 * candidature.soumise (écouté) et paiement.confirme (publié).
 */
@Component
public class EvenementsPaiement {

    // TODO 10a (difficile) : écouter le sujet "candidature.soumise" (annotation @KafkaListener).
    // Lire le JSON (enveloppe eventId / type / version / occurredAt / data), ignorer l'événement si son
    // eventId est déjà dans EvenementTraite, sinon créer la CandidatureConnue et noter l'eventId.
    // Avant cela : vérifier que spring-kafka est dans pom.xml et configurer Kafka dans application.yml.
    public void surCandidatureSoumise(String message) {
        throw new UnsupportedOperationException("TODO 10a");
    }

    // TODO 10b (moyen) : publier "paiement.confirme" (clé du message = candidatureId), une seule fois par
    // paiement. Aucune donnée sensible : pas de numéro de téléphone.
    public void publierPaiementConfirme(Paiement paiement) {
        throw new UnsupportedOperationException("TODO 10b");
    }
}
