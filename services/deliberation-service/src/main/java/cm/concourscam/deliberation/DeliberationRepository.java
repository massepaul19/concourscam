package cm.concourscam.deliberation;

import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliberationRepository extends JpaRepository<Deliberation, UUID> {

}
