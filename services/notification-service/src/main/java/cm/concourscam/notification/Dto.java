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

    /** +237677000000 devient +2376****0000 (5 premiers et 4 derniers caractères). Un e-mail reste tel quel. */
    public static String masquerDestinataire(String destinataire) {
        if (destinataire == null || destinataire.contains("@")) return destinataire;
        if (destinataire.length() <= 9) return "****";
        return destinataire.substring(0, 5) + "****" + destinataire.substring(destinataire.length() - 4);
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
