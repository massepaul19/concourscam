package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.Candidat;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Simulation de l'API EtatCivil+ (#70). Règles de la simulation : nom, prénoms et lieu de naissance
 * renseignés, date de naissance dans le passé. À remplacer par un appel HTTP au vrai service :
 * seul le corps de verifier() change.
 */
@Component
class ClientEtatCivil {

    private final boolean actif;

    ClientEtatCivil(@Value("${candidature.etat-civil.actif:true}") boolean actif) {
        this.actif = actif;
    }

    /** Renvoie null si l'acte est reconnu, sinon la raison du refus. */
    String verifier(Candidat p) {
        if (!actif) return null;
        if (vide(p.nom()) || vide(p.prenoms())) {
            return "L'acte de naissance ne peut pas être vérifié : nom ou prénoms manquants dans votre profil.";
        }
        if (vide(p.lieuNaissance())) {
            return "L'acte de naissance ne peut pas être vérifié : lieu de naissance manquant dans votre profil.";
        }
        if (p.dateNaissance() == null || !p.dateNaissance().isBefore(LocalDate.now())) {
            return "L'acte de naissance ne peut pas être vérifié : date de naissance invalide.";
        }
        return null;
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }
}
