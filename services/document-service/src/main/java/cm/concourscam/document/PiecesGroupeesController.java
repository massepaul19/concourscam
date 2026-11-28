package cm.concourscam.document;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

/** Lecture groupée pour candidature-service. Ne le rappelle jamais. */
@RestController
@RequestMapping("/api/documents/pieces")
public class PiecesGroupeesController {

    private final Depot depot;
    private final boolean agentSansEtablissement;

    PiecesGroupeesController(Depot depot,
            @Value("${document.agent-sans-etablissement-autorise:false}") boolean agentSansEtablissement) {
        this.depot = depot;
        this.agentSansEtablissement = agentSansEtablissement;
    }

    @GetMapping
    List<Depot.PieceDeCandidature> lister(@RequestParam("candidatureId") List<UUID> ids) {
        Utilisateur u = Utilisateur.courant();
        if (!u.estCandidat() && !u.estAgent()) {
            throw ApiException.refuse("Cette action est réservée aux rôles candidat et agent.");
        }
        if (ids.size() > 100) throw ApiException.invalide("candidatureId", "100 identifiants au maximum.");
        if (ids.isEmpty()) return List.of();
        boolean agent = u.estAgent() && (u.etablissementId() != null || agentSansEtablissement);
        return depot.piecesVisibles(ids, u.estCandidat() ? u.uuid() : null, agent, u.etablissementId());
    }
}
