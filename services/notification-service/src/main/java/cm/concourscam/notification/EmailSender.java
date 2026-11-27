package cm.concourscam.notification;

import org.springframework.stereotype.Component;

/** Envoi d'e-mails. En développement : on écrit seulement dans les logs, rien ne part. */
@Component
public class EmailSender {

    /**
     * TODO 10 (facile) : écrire dans les logs « E-MAIL vers <adresse> : <message> »
     * et renvoyer ResultatEnvoi.succes(). L'envoi réel viendra plus tard.
     */
    public ResultatEnvoi envoyer(String adresse, String message) {
        throw new UnsupportedOperationException("TODO 10");
    }
}
