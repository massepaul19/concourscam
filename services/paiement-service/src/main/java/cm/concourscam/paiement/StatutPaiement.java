package cm.concourscam.paiement;

/** État d'un paiement. EN_ATTENTE peut évoluer ; les trois autres sont définitifs. */
public enum StatutPaiement {
    EN_ATTENTE,
    CONFIRME,
    ECHEC,
    EXPIRE;

    public boolean estDefinitif() {
        return this != EN_ATTENTE;
    }
}
