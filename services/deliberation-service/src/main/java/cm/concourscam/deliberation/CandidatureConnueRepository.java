package cm.concourscam.deliberation;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidatureConnueRepository extends JpaRepository<CandidatureConnue, String> {
    List<CandidatureConnue> findByConcoursId(UUID concoursId);
}
