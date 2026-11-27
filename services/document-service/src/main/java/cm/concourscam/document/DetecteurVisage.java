package cm.concourscam.document;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfRect;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;

/** Détection de visage avec OpenCV (modèle Haar : haarcascade_frontalface_default.xml). */
final class DetecteurVisage {

    private static final String MODELE = "/opencv/haarcascade_frontalface_default.xml";
    private static final int LARGEUR_MAX = 800;
    private static final Object VERROU = new Object();
    private static CascadeClassifier classifieur;

    private DetecteurVisage() {}

    /** Chargé au premier usage : bibliothèque native, puis modèle copié dans un fichier temporaire. */
    private static synchronized CascadeClassifier classifieur() {
        if (classifieur == null) {
            try {
                nu.pattern.OpenCV.loadLocally();
                Path fichier = Files.createTempFile("haarcascade", ".xml");
                fichier.toFile().deleteOnExit();
                try (InputStream in = DetecteurVisage.class.getResourceAsStream(MODELE)) {
                    if (in == null) {
                        throw new IllegalStateException("Modèle introuvable dans les ressources : " + MODELE);
                    }
                    Files.copy(in, fichier, StandardCopyOption.REPLACE_EXISTING);
                }
                CascadeClassifier c = new CascadeClassifier(fichier.toString());
                if (c.empty()) {
                    throw new IllegalStateException("Modèle de détection illisible : " + MODELE);
                }
                classifieur = c;
            } catch (IOException e) {
                throw new IllegalStateException("Chargement du modèle de détection impossible", e);
            }
        }
        return classifieur;
    }

    static boolean contientVisage(BufferedImage image) {
        int w = image.getWidth(), h = image.getHeight();
        double echelle = Math.min(1.0, (double) LARGEUR_MAX / w);
        int lw = Math.max(1, (int) Math.round(w * echelle));
        int lh = Math.max(1, (int) Math.round(h * echelle));

        BufferedImage gris = new BufferedImage(lw, lh, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gris.createGraphics();
        g.drawImage(image, 0, 0, lw, lh, null);
        g.dispose();

        CascadeClassifier modele = classifieur();   // charge d'abord la bibliothèque native : Mat en a besoin
        Mat mat = new Mat(lh, lw, CvType.CV_8UC1);
        mat.put(0, 0, ((DataBufferByte) gris.getRaster().getDataBuffer()).getData());
        Imgproc.equalizeHist(mat, mat);
        MatOfRect visages = new MatOfRect();
        try {
            synchronized (VERROU) {   // le détecteur n'est pas utilisable par plusieurs fils à la fois
                modele.detectMultiScale(mat, visages, 1.1, 5, 0, new Size(lw / 8.0, lh / 8.0), new Size());
            }
            return !visages.empty();
        } finally {
            mat.release();
            visages.release();
        }
    }
}
