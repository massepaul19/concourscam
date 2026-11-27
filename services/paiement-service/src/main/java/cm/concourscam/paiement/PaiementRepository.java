package cm.concourscam.paiement;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaiementRepository extends JpaRepository<Paiement, UUID> {

    boolean existsByCandidatureIdAndStatut(UUID candidatureId, StatutPaiement statut);

    Optional<Paiement> findByReferenceOperateur(String referenceOperateur);

    // TODO 6 (moyen) : ajouter ici les méthodes de recherche dont GET /api/paiements a besoin
    // (par candidat, par établissement, avec les filtres candidatureId, concoursId, statut).
    // Spring Data crée la requête à partir du nom de la méthode.
}
