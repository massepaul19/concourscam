package cm.concourscam.deliberation;

import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotaRepository extends JpaRepository<Quota, UUID> {
    List<Quota> findByConcoursId(UUID concoursId);
    void deleteByConcoursId(UUID concoursId);
}
