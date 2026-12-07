package cm.concourscam.notification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/** Crée un lot et publie un message par contact. Sans RabbitMQ (développement), traite directement. */
@Service
public class LotService {

    private final ContactRepository contacts;
    private final LotRepository lots;
    private final SmsBatchConsumer consumer;
    private final ObjectProvider<RabbitTemplate> rabbit;
    private final ObjectMapper json;

    public LotService(ContactRepository contacts, LotRepository lots, SmsBatchConsumer consumer,
                      ObjectProvider<RabbitTemplate> rabbit, ObjectMapper json) {
        this.contacts = contacts;
        this.lots = lots;
        this.consumer = consumer;
        this.rabbit = rabbit;
        this.json = json;
    }

    public Lot lancer(String concoursId, String type, String message) {
        List<Contact> liste = contacts.findByConcoursId(concoursId);
        Lot lot = lots.save(new Lot(concoursId, type, message, liste.size()));
        RabbitTemplate rt = rabbit.getIfAvailable();
        for (Contact c : liste) {
            String texte = "ANNONCE".equals(type)
                    ? message
                    : ModeleMessage.texte(TypeNotification.valueOf(type), c.numero());
            String corps;
            try {
                corps = json.writeValueAsString(Map.of(
                        "lotId", lot.getId(), "candidatureId", c.candidatureId(), "texte", texte));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException(e);
            }
            try {
                if (rt != null) rt.convertAndSend(RabbitConfig.FILE_SMS_LOT, corps);
                else consumer.recevoir(corps);
            } catch (AmqpException e) {
                throw ApiException.indisponible("FILE_INDISPONIBLE", "La file d'envoi ne répond pas.");
            }
        }
        return lots.findById(lot.getId()).orElse(lot);
    }
}
