package cm.concourscam.deliberation;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CopieRepository extends JpaRepository<Copie, UUID> {
    boolean existsByEpreuveIdAndNumeroCandidature(UUID epreuveId, String numeroCandidature);
    boolean existsByNumeroCopie(String numeroCopie);
    List<Copie> findByEpreuveId(UUID epreuveId);
    Page<Copie> findByEpreuveIdAndStatut(UUID epreuveId, StatutCopie statut, Pageable pageable);

    /** Copies de l'épreuve ayant moins de deux corrections et pas encore corrigées par ce correcteur. */
    @Query("""
            select c from Copie c
            where c.epreuveId = :epreuveId and c.statut in :statuts
              and not exists (select 1 from Correction k where k.copieId = c.id and k.correcteurId = :correcteurId)
            order by c.numeroCopie
            """)
    Page<Copie> aCorriger(@Param("epreuveId") UUID epreuveId, @Param("statuts") Collection<StatutCopie> statuts,
                          @Param("correcteurId") String correcteurId, Pageable pageable);
}
