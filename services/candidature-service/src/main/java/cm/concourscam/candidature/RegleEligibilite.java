package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.RegleDistante;
import java.time.LocalDate;

/** Une règle d'éligibilité (patron Strategy) : une implémentation par type de règle du concours. */
interface RegleEligibilite {

    /** Ce que l'on sait du candidat. */
    record Profil(LocalDate naissance, String diplome, String serie) {}

    /** Type de règle géré (AGE, DIPLOME, SERIE_BAC). */
    String type();

    /** 409 PROFIL_INCOMPLET si le profil ne contient pas de quoi contrôler cette règle. */
    void exigerProfil(Profil p);

    /** 422 si le candidat ne remplit pas la règle. */
    void controler(RegleDistante r, Profil p);
}
