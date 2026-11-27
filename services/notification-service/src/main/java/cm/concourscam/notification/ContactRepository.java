package cm.concourscam.notification;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ContactRepository extends MongoRepository<Contact, String> {
    List<Contact> findByConcoursId(String concoursId);
}
