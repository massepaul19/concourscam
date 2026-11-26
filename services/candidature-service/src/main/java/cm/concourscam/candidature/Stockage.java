package cm.concourscam.candidature;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Stockage des pièces dans MinIO. Le bucket est créé au premier envoi. */
@Component
class Stockage {

    private static final Logger log = LoggerFactory.getLogger(Stockage.class);

    private final MinioClient client;
    private final String bucket;
    private volatile boolean pret = false;

    Stockage(@Value("${candidature.minio.endpoint:http://localhost:9000}") String endpoint,
             @Value("${candidature.minio.access-key:concourscam}") String accessKey,
             @Value("${candidature.minio.secret-key:concourscam}") String secretKey,
             @Value("${candidature.minio.bucket:candidatures}") String bucket) {
        this.client = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.bucket = bucket;
    }

    /** Clé de l'objet : une candidature, une pièce. */
    static String cle(UUID candidatureId, UUID pieceId) {
        return candidatureId + "/" + pieceId;
    }

    void enregistrer(String cle, byte[] donnees, String typeMime) {
        try {
            preparer();
            client.putObject(PutObjectArgs.builder().bucket(bucket).object(cle)
                    .stream(new ByteArrayInputStream(donnees), donnees.length, -1)
                    .contentType(typeMime).build());
        } catch (Exception e) {
            throw indisponible(e);
        }
    }

    byte[] lire(String cle) {
        try (InputStream in = client.getObject(GetObjectArgs.builder().bucket(bucket).object(cle).build())) {
            return in.readAllBytes();
        } catch (Exception e) {
            throw indisponible(e);
        }
    }

    /** Suppression au mieux : une erreur est journalisée, sans bloquer la requête. */
    void supprimer(String cle) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(cle).build());
        } catch (Exception e) {
            log.warn("Suppression impossible de {} : {}", cle, e.toString());
        }
    }

    private synchronized void preparer() throws Exception {
        if (pret) return;
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
        pret = true;
    }

    private static ApiException indisponible(Exception e) {
        log.error("Stockage des pièces indisponible", e);
        return ApiException.indisponible("STOCKAGE_INDISPONIBLE",
                "Le stockage des pièces ne répond pas. Réessayez dans un instant.");
    }
}
