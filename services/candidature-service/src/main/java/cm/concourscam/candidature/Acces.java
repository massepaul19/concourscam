package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.Candidature;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Règles de visibilité : qui peut lire ou modifier quelle candidature. */
@Component
class Acces {

    private final Depot depot;
    private final boolean agentSansEtablissement;

    Acces(Depot depot,
          @Value("${candidature.agent-sans-etablissement-autorise:false}") boolean agentSansEtablissement) {
        this.depot = depot;
        this.agentSansEtablissement = agentSansEtablissement;
    }

    /** L'établissement de l'agent est lu dans la revendication « etablissement_id » de son jeton. */
    boolean agentPeutVoir(Utilisateur u, UUID etablissementId) {
        if (u.etablissementId() == null) return agentSansEtablissement;
        return u.etablissementId().equals(etablissementId.toString());
    }

    /** Lecture : le candidat propriétaire, ou un agent (candidature soumise, de son établissement). */
    Candidature lire(UUID id, Utilisateur u) {
        if (!u.estCandidat() && !u.estAgent()) {
            throw ApiException.refuse("Cette action est réservée aux rôles candidat et agent.");
        }
        Candidature c = depot.trouver(id).orElseThrow(Acces::introuvable);
        boolean proprietaire = u.estCandidat() && c.candidat().id().equals(u.uuid());
        boolean agent = u.estAgent() && !"BROUILLON".equals(c.statut())
                && agentPeutVoir(u, c.concours().etablissement().id());
        if (!proprietaire && !agent) throw introuvable();
        return c;
    }

    /** Écriture : seulement le candidat propriétaire. */
    Candidature posseder(UUID id, Utilisateur u) {
        u.exiger("candidat");
        Candidature c = depot.trouver(id).orElseThrow(Acces::introuvable);
        if (!c.candidat().id().equals(u.uuid())) throw introuvable();
        return c;
    }

    static void brouillon(Candidature c) {
        if (!"BROUILLON".equals(c.statut())) {
            throw ApiException.conflit("CANDIDATURE_NON_MODIFIABLE", "Cette candidature n'est plus modifiable.");
        }
    }

    static ApiException introuvable() {
        return ApiException.introuvable("Aucune candidature ne correspond à cet identifiant.");
    }
}
