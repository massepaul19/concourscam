package cm.concourscam.deliberation;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Publication de deliberation.cloturee (contracts/events/deliberation.cloturee.json). */
@Component
public class EvenementsDeliberation {

    private final PublicateurKafka kafka;

    EvenementsDeliberation(PublicateurKafka kafka) { this.kafka = kafka; }

    /** Publié après la validation de la transaction : jamais d'événement pour une clôture annulée. */
    public void publierCloture(Deliberation d, long admis, long listeAttente, long refuses) {
        Runnable envoi = () -> kafka.publier("deliberation.cloturee", d.getConcoursId().toString(),
                PublicateurKafka.donnees("concoursId", d.getConcoursId(), "clotureeLe", d.getClotureeLe(),
                        "nombreAdmis", admis, "nombreListeAttente", listeAttente, "nombreRefuses", refuses));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { envoi.run(); }
            });
        } else {
            envoi.run();
        }
    }
}
