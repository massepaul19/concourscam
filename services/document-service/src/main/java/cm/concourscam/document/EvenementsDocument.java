package cm.concourscam.document;

import org.springframework.stereotype.Component;

/** Événements Kafka et génération de la convocation. Schémas : contracts/events/. */
@Component
public class EvenementsDocument {

    /**
     * TODO 6 (moyen) : écouter candidat.affecte (groupe de consommateurs : document-service).
     * Mémoriser candidatureId, numero, centre, salle, numeroPlace, dateEpreuve.
     * Ajouter spring.kafka.bootstrap-servers (localhost:9092) dans application.yml.
     * Ne pas traiter deux fois le même eventId.
     */
    public void candidatAffecte(String message) {
        throw new UnsupportedOperationException("TODO 6");
    }

    /**
     * TODO 7 (difficile) : générer la convocation PDF : nom, numéro, centre, salle, place, date, et un QR code
     * qui contient le candidatureId. Ajouter PDFBox et ZXing dans pom.xml (PDFBox 3.0.8 est déjà utilisé dans resultat-service).
     * Test : le PDF s'ouvre et le QR code se relit.
     */
    public byte[] genererConvocation(Object affectation) {
        throw new UnsupportedOperationException("TODO 7");
    }
}
