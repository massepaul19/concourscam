package cm.concourscam.deliberation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EvenementsDeliberation {

    private static final Logger LOG = LoggerFactory.getLogger(EvenementsDeliberation.class);

    // TODO 13a (reporté avec Kafka) : écouter candidature.soumise et remplir CandidatureConnue.
    // En attendant : scripts/test/charger-candidatures-connues.sh

    // TODO 13b (reporté avec Kafka) : publier deliberation.cloturee (contracts/events/deliberation.cloturee.json).
    public void publierCloture(Deliberation d, long admis, long listeAttente, long refuses) {
        LOG.info("Kafka désactivé : deliberation.cloturee non publié (concours {})", d.getConcoursId());
    }
}
