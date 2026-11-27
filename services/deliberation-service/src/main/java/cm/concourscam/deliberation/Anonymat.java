package cm.concourscam.deliberation;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/** Numéro de copie aléatoire (A-0457), sans lien avec le numéro de candidature. */
@Component
public class Anonymat {

    private final SecureRandom hasard = new SecureRandom();
    private final CopieRepository copies;

    Anonymat(CopieRepository copies) {
        this.copies = copies;
    }

    /** 4 chiffres d'abord ; si l'espace se remplit, 6 chiffres. */
    public String nouveauNumeroCopie() {
        for (int essai = 0; ; essai++) {
            String numero = essai < 20 ? String.format("A-%04d", hasard.nextInt(10_000))
                                       : String.format("A-%06d", hasard.nextInt(1_000_000));
            if (!copies.existsByNumeroCopie(numero)) return numero;
        }
    }
}
