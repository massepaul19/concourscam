package cm.concourscam.notification;

/**
 * Nom de la file des SMS en lot. Tant que RabbitMQ n'est pas activé (voir application.yml),
 * cette classe ne contient que des constantes. À l'activation, l'architecte y déclare la file
 * (@Bean Queue) et le convertisseur JSON.
 */
public final class RabbitConfig {

    public static final String FILE_SMS_LOT = "notification.sms.lot";

    private RabbitConfig() {
    }
}
