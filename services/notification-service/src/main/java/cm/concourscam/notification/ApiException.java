package cm.concourscam.notification;

import java.util.List;

/** Erreur métier : le gestionnaire d'erreurs la transforme en réponse du contrat. */
public class ApiException extends RuntimeException {
    private final int status;
    private final String code;
    private final String title;
    private final List<Erreur.ErreurChamp> erreurs;

    ApiException(int status, String code, String title, String detail, List<Erreur.ErreurChamp> erreurs) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
        this.erreurs = erreurs;
    }

    static ApiException introuvable(String detail) {
        return new ApiException(404, "RESSOURCE_INTROUVABLE", "Ressource introuvable", detail, null);
    }

    static ApiException conflit(String code, String detail) {
        return new ApiException(409, code, "Conflit", detail, null);
    }

    static ApiException refuse(String detail) {
        return new ApiException(403, "ACCES_REFUSE", "Accès refusé", detail, null);
    }

    static ApiException nonAuthentifie() {
        return new ApiException(401, "NON_AUTHENTIFIE", "Non authentifié",
                "Un jeton valide est obligatoire pour cette action.", null);
    }

    /** 400 avec un code propre au service (ex. FILIERE_INVALIDE). */
    static ApiException requeteInvalide(String code, String detail) {
        return new ApiException(400, code, "Requête invalide", detail, null);
    }

    /** 422 : le candidat ne remplit pas une règle d'éligibilité. */
    static ApiException nonEligible(String code, String detail) {
        return new ApiException(422, code, "Candidat non éligible", detail, null);
    }

    /** 503 : un service ou le stockage dont dépend la requête ne répond pas. */
    static ApiException indisponible(String code, String detail) {
        return new ApiException(503, code, "Service indisponible", detail, null);
    }

    static ApiException invalide(String champ, String message) {
        return invalide(List.of(new Erreur.ErreurChamp(champ, message)));
    }

    static ApiException invalide(List<Erreur.ErreurChamp> erreurs) {
        return new ApiException(400, "VALIDATION_ECHEC", "Requête invalide",
                "Un ou plusieurs champs sont invalides.", erreurs);
    }

    int status() { return status; }
    String code() { return code; }
    String title() { return title; }
    List<Erreur.ErreurChamp> erreurs() { return erreurs; }
}
