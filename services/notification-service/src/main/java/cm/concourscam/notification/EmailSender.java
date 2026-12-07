package cm.concourscam.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Envoi d'e-mails. En développement : on écrit seulement dans les logs, rien ne part. */
@Component
public class EmailSender {

    private static final Logger LOG = LoggerFactory.getLogger(EmailSender.class);

    public ResultatEnvoi envoyer(String adresse, String message) {
        LOG.info("E-MAIL vers {} : {}", adresse, message);
        return ResultatEnvoi.succes();
    }
}
