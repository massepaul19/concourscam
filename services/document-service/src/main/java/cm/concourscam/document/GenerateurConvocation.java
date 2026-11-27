package cm.concourscam.document;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.springframework.stereotype.Component;

/** Fabrique le PDF de convocation. Le QR code contient le candidatureId. */
@Component
class GenerateurConvocation {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH'h'mm");

    byte[] generer(DepotAffectation.Affectation a, String nom, String prenoms) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            var matrice = new QRCodeWriter().encode(a.candidatureId().toString(), BarcodeFormat.QR_CODE, 300, 300);
            var qr = LosslessFactory.createFromImage(doc, MatrixToImageWriter.toBufferedImage(matrice));

            try (PDPageContentStream flux = new PDPageContentStream(doc, page)) {
                var gras = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
                var normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
                ecrire(flux, gras, 18, 770, "ConcoursCam - Convocation");
                String[] lignes = {
                        "Nom : " + nom,
                        "Prénoms : " + prenoms,
                        "Numéro : " + a.numero(),
                        "Centre : " + a.centre(),
                        "Salle : " + a.salle(),
                        "Place : " + a.numeroPlace(),
                        "Date de l'épreuve : "
                                + DATE.format(a.dateEpreuve().withOffsetSameInstant(ZoneOffset.ofHours(1)))
                };
                float y = 720;
                for (String ligne : lignes) {
                    ecrire(flux, normal, 12, y, ligne);
                    y -= 24;
                }
                flux.drawImage(qr, 60, y - 170, 160, 160);
            }
            doc.save(sortie);
            return sortie.toByteArray();
        } catch (IOException | WriterException e) {
            throw new IllegalStateException("Génération de la convocation impossible", e);
        }
    }

    private static void ecrire(PDPageContentStream flux, PDType1Font police, int taille, float y, String texte)
            throws IOException {
        flux.beginText();
        flux.setFont(police, taille);
        flux.newLineAtOffset(60, y);
        // Helvetica ne connaît pas tous les caractères : les autres deviennent « ? ».
        flux.showText(texte.replace('’', '\'').replaceAll("[^\\x20-\\x7E\\xA0-\\xFF]", "?"));
        flux.endText();
    }
}
