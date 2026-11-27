package cm.concourscam.paiement;

/** Ce que paiement-service attend d'un opérateur Mobile Money (réel ou simulé). */
public interface MobileMoneyProvider {

    /**
     * Demande à l'opérateur d'envoyer une demande de confirmation au téléphone du payeur.
     *
     * @return la référence de la transaction chez l'opérateur
     */
    String demanderPaiement(Operateur operateur, String telephone, long montant);

    /** Interroge l'opérateur sur l'état actuel d'une transaction. */
    ResultatOperateur verifier(String referenceOperateur);
}
