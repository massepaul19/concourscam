package cm.concourscam.candidature;

import cm.concourscam.candidature.Dto.Candidat;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Profil du candidat connecté. */
@RestController
@RequestMapping("/api/candidats/moi")
class CandidatController {

    private final Depot depot;

    CandidatController(Depot depot) {
        this.depot = depot;
    }

    @GetMapping
    Candidat obtenir() {
        Utilisateur u = Utilisateur.courant();
        u.exiger("candidat");
        return depot.candidat(u.uuid())
                .orElseThrow(() -> ApiException.introuvable("Le profil n'a pas encore été renseigné."));
    }

    @PutMapping
    Candidat enregistrer(@RequestBody Candidat c) {
        Utilisateur u = Utilisateur.courant();
        u.exiger("candidat");
        LocalDate aujourdhui = LocalDate.now(Referentiels.CAMEROUN);
        new Validation()
                .requis("nom", c.nom(), 1, 100)
                .requis("prenoms", c.prenoms(), 1, 150)
                .si(c.dateNaissance() == null, "dateNaissance", "Obligatoire.")
                .si(c.dateNaissance() != null
                                && (!c.dateNaissance().isBefore(aujourdhui) || c.dateNaissance().getYear() < 1900),
                        "dateNaissance", "Date de naissance invalide.")
                .valeur("sexe", c.sexe(), Referentiels.SEXES)
                .requis("telephone", c.telephone(), 1, 20)
                .motif("telephone", c.telephone(), Referentiels.TELEPHONE,
                        "Format attendu : +237 suivi de 9 chiffres, sans espace.")
                .valeur("diplome", c.diplome(), Referentiels.DIPLOMES)
                .optionnel("lieuNaissance", c.lieuNaissance(), 100)
                .optionnel("nationalite", c.nationalite(), 60)
                .optionnel("serie", c.serie(), 10)
                .si(c.anneeObtentionDiplome() != null
                                && (c.anneeObtentionDiplome() < 1980 || c.anneeObtentionDiplome() > 2100),
                        "anneeObtentionDiplome", "Doit être compris entre 1980 et 2100.")
                .lever();
        depot.enregistrerCandidat(u.uuid(), u.email(), c);
        return depot.candidat(u.uuid()).orElseThrow();
    }
}
