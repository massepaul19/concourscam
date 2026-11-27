package cm.concourscam.deliberation;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class CalculClassement {
    // TODO 10 (difficile) : moyenne pondérée par coefficient (2 décimales),
    // rang par filière, puis ADMIS / LISTE_ATTENTE / REFUSE selon les quotas.
    public List<ResultatCandidat> calculer(UUID concoursId) {
        throw new UnsupportedOperationException("TODO 10");
    }
}
