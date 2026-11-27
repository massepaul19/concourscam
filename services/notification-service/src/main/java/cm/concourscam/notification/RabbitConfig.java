package cm.concourscam.notification;

/**
 * Nom de la file des SMS en lot. Tant que RabbitMQ n'est pas activé (voir application.yml),
 * cette classe ne contient que des constantes.
 *
 * TODO 7c (moyen) : quand RabbitMQ est activé, déclarer ici la file avec un @Bean Queue
 * et un convertisseur JSON (Jackson2JsonMessageConverter).
 */
public final class RabbitConfig {

    public static final String FILE_SMS_LOT = "notification.sms.lot";

    private RabbitConfig() {
    }
}
