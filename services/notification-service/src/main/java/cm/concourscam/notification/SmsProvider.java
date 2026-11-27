package cm.concourscam.notification;

/** Un fournisseur de SMS. En développement : SmsSimulator. Plus tard : un vrai opérateur. */
public interface SmsProvider {
    ResultatEnvoi envoyer(String telephone, String message);
}
