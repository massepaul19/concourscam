package cm.concourscam.deliberation;

import org.springframework.stereotype.Component;

@Component
public class EvenementsDeliberation {
    // TODO 13a (moyen) : écouter candidature.soumise et remplir CandidatureConnue.
    // Un même événement reçu deux fois ne doit rien casser.

    // TODO 13b (moyen) : publier deliberation.cloturee, une seule fois par concours,
    // en suivant contracts/events/deliberation.cloturee.json.
    public void publierCloture(Deliberation deliberation) {
        throw new UnsupportedOperationException("TODO 13b");
    }
}
