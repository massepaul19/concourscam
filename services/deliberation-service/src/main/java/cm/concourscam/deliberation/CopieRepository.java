package cm.concourscam.deliberation;

import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CopieRepository extends JpaRepository<Copie, UUID> {
    boolean existsByEpreuveIdAndNumeroCandidature(UUID epreuveId, String numeroCandidature);
    Page<Copie> findByEpreuveIdAndStatut(UUID epreuveId, StatutCopie statut, Pageable pageable);
    // TODO 7 : requête des copies à corriger par un correcteur donné
}
