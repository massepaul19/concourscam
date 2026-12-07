package cm.concourscam.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Faux fournisseur de SMS pour le développement et les tests. */
@Component
public class SmsSimulator implements SmsProvider {

    private static final Logger LOG = LoggerFactory.getLogger(SmsSimulator.class);

    @Override
    public ResultatEnvoi envoyer(String telephone, String message) {
        if (telephone == null || telephone.endsWith("00")) {
            return ResultatEnvoi.echec("numéro refusé par le simulateur");
        }
        LOG.info("SMS vers {} : {}", Dto.masquerDestinataire(telephone), message);
        return ResultatEnvoi.succes();
    }
}
