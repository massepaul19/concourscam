package cm.concourscam.paiement;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tâche qui s'exécute toute seule chaque minute. */
@Component
public class ExpirationPaiements {

    // TODO 9 (facile) : trouver les paiements EN_ATTENTE dont expire_le est dépassé et les passer à EXPIRE
    // (Paiement.expirer, puis les enregistrer). Il faudra une méthode de recherche dans PaiementRepository.
    @Scheduled(fixedDelay = 60_000)
    public void expirerLesPaiementsEnRetard() {
        // à écrire
    }
}
