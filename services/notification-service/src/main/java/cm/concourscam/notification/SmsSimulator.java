package cm.concourscam.notification;

import org.springframework.stereotype.Component;

/** Faux fournisseur de SMS pour le développement et les tests. */
@Component
public class SmsSimulator implements SmsProvider {

    /**
     * TODO 5 (moyen) :
     * - un numéro qui se termine par 00 : renvoyer ResultatEnvoi.echec("numéro refusé par le simulateur") ;
     * - sinon : écrire dans les logs « SMS vers +2376****0000 : <message> » (numéro masqué !)
     *   et renvoyer ResultatEnvoi.succes().
     */
    @Override
    public ResultatEnvoi envoyer(String telephone, String message) {
        throw new UnsupportedOperationException("TODO 5");
    }
}
