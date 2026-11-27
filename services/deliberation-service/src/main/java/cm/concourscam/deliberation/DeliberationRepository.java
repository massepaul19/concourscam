package cm.concourscam.deliberation;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliberationRepository extends JpaRepository<Deliberation, UUID> {

    default boolean cloturee(UUID concoursId) {
        return findById(concoursId).map(d -> d.getStatut() == StatutDeliberation.CLOTUREE).orElse(false);
    }
}
