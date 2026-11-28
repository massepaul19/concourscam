package cm.concourscam.document;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

/** Pièces suspectées d'être dupliquées entre candidats. */
@RestController
@RequestMapping("/api/documents")
public class DoublonController {

    private final Depot depot;
    private final boolean agentSansEtablissement;

    DoublonController(Depot depot,
                      @Value("${document.agent-sans-etablissement-autorise:false}") boolean agentSansEtablissement) {
        this.depot = depot;
        this.agentSansEtablissement = agentSansEtablissement;
    }

    @GetMapping("/concours/{concoursId}/doublons")
    List<Depot.Doublon> doublons(@PathVariable("concoursId") UUID concoursId) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("agent");
        if (u.etablissementId() == null && !agentSansEtablissement) {
            throw ApiException.introuvable("Concours introuvable.");
        }
        return depot.doublons(concoursId, u.etablissementId());
    }
}
