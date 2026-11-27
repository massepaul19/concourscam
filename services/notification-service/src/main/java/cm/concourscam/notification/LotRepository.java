package cm.concourscam.notification;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface LotRepository extends MongoRepository<Lot, String> {
}
