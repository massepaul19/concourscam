package cm.concourscam.paiement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Point d'entrée de paiement-service (port 8083). */
@SpringBootApplication
@EnableScheduling
public class PaiementApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaiementApplication.class, args);
    }
}
