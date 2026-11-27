package cm.concourscam.deliberation;

import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResultatCandidatRepository extends JpaRepository<ResultatCandidat, UUID> {
    Page<ResultatCandidat> findByConcoursId(UUID concoursId, Pageable pageable);
    void deleteByConcoursId(UUID concoursId);
    // TODO 11 : filtres filiereId et decision
}
