package cm.concourscam.deliberation;

import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CorrectionRepository extends JpaRepository<Correction, UUID> {
    List<Correction> findByCopieId(UUID copieId);
    boolean existsByCopieIdAndCorrecteurId(UUID copieId, String correcteurId);
}
