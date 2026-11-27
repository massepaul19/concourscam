package cm.concourscam.document;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Photo d'identité : contrôle de taille, recadrage centré 35 x 45 mm (413 x 531 px), fond blanc, JPEG. */
final class NormalisateurPhoto {

    static final int LARGEUR = 413;
    static final int HAUTEUR = 531;
    /** Valeurs provisoires (le contrat ne les fixe pas). */
    static final int MIN_LARGEUR = 200;
    static final int MIN_HAUTEUR = 250;

    private NormalisateurPhoto() {}

    static byte[] normaliser(byte[] donnees) throws IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(donnees));
        if (src == null || src.getWidth() < MIN_LARGEUR || src.getHeight() < MIN_HAUTEUR || !contientVisage(src)) {
            throw ApiException.requeteInvalide("PHOTO_INUTILISABLE",
                    "Photo inutilisable : visage non détecté ou image trop petite.");
        }
        int w = src.getWidth(), h = src.getHeight();
        double ratio = (double) LARGEUR / HAUTEUR;
        int cw = w, ch = h;
        if ((double) w / h > ratio) cw = (int) Math.round(h * ratio);
        else ch = (int) Math.round(w / ratio);
        int x = (w - cw) / 2, y = (h - ch) / 2;

        BufferedImage sortie = new BufferedImage(LARGEUR, HAUTEUR, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sortie.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, LARGEUR, HAUTEUR);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(src, 0, 0, LARGEUR, HAUTEUR, x, y, x + cw, y + ch, null);
        g.dispose();

        ByteArrayOutputStream flux = new ByteArrayOutputStream();
        ImageIO.write(sortie, "jpg", flux);
        return flux.toByteArray();
    }

    /** PROVISOIRE : toujours vrai. À remplacer par OpenCV (haarcascade) quand le modèle sera disponible. */
    static boolean contientVisage(BufferedImage image) {
        return true;
    }
}
