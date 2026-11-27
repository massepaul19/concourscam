package cm.concourscam.deliberation;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResultatCandidatRepository extends JpaRepository<ResultatCandidat, UUID> {
    Page<ResultatCandidat> findByConcoursId(UUID concoursId, Pageable pageable);
    Page<ResultatCandidat> findByConcoursIdAndFiliereId(UUID concoursId, UUID filiereId, Pageable pageable);
    Page<ResultatCandidat> findByConcoursIdAndDecision(UUID concoursId, Decision decision, Pageable pageable);
    Page<ResultatCandidat> findByConcoursIdAndFiliereIdAndDecision(UUID concoursId, UUID filiereId,
                                                                   Decision decision, Pageable pageable);
    long countByConcoursIdAndDecision(UUID concoursId, Decision decision);
    void deleteByConcoursId(UUID concoursId);
}
