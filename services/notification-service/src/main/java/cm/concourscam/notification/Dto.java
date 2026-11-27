package cm.concourscam.notification;

import java.time.Instant;

/** Les objets échangés par l'API. Ils suivent exactement le contrat notification-service.yaml. */
public final class Dto {

    private Dto() {
    }

    public record NotificationDto(String id, String candidatureId, Canal canal, TypeNotification type,
                                  StatutNotification statut, String destinataire, String message,
                                  Instant creeLe, Instant envoyeLe) {
    }

    public record LotRequete(String concoursId, String type, String message) {
    }

    public record LotDto(String id, String concoursId, String type, StatutLot statut,
                         int total, int envoyes, int echecs, Instant creeLe) {
    }

    /**
     * TODO 4 (facile) : masquer le destinataire.
     * +237677000000 devient +2376****0000 (on garde les 5 premiers et les 4 derniers caractères).
     * Une adresse e-mail est renvoyée telle quelle.
     */
    public static String masquerDestinataire(String destinataire) {
        throw new UnsupportedOperationException("TODO 4");
    }

    public static NotificationDto de(Notification n) {
        return new NotificationDto(n.getId(), n.getCandidatureId(), n.getCanal(), n.getType(), n.getStatut(),
                masquerDestinataire(n.getDestinataire()), n.getMessage(), n.getCreeLe(), n.getEnvoyeLe());
    }

    public static LotDto de(Lot l) {
        return new LotDto(l.getId(), l.getConcoursId(), l.getType(), l.getStatut(),
                l.getTotal(), l.getEnvoyes(), l.getEchecs(), l.getCreeLe());
    }
}
