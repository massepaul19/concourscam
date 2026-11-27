package cm.concourscam.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    Page<Notification> findByCandidatId(String candidatId, Pageable pageable);
    Page<Notification> findByCandidatureId(String candidatureId, Pageable pageable);
}
