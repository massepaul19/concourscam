package cm.concourscam.paiement;

import org.springframework.stereotype.Component;

/**
 * Faux opérateur pour le développement et les tests. Règles (provisoires) :
 * - numéro finissant par 00 : échec (SOLDE_INSUFFISANT) ;
 * - numéro finissant par 99 : l'opérateur ne répond jamais (le paiement finira par expirer) ;
 * - tout autre numéro : confirmé 3 secondes après la demande.
 */
@Component
public class MobileMoneySimulator implements MobileMoneyProvider {

    // TODO 4 (moyen) : mémoriser chaque demande (référence, téléphone, heure) dans une Map en mémoire,
    // pour que verifier() puisse répondre selon les règles ci-dessus.
    // Idée de référence : "SIM-" + un UUID.

    @Override
    public String demanderPaiement(Operateur operateur, String telephone, long montant) {
        throw new UnsupportedOperationException("TODO 4");
    }

    @Override
    public ResultatOperateur verifier(String referenceOperateur) {
        throw new UnsupportedOperationException("TODO 4");
    }
}
