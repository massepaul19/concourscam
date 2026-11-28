package cm.concourscam.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RoutesConfig {
    @Bean
    RouteLocator routes(
            RouteLocatorBuilder b,
            @Value("${gateway.url.concours:http://localhost:8081}") String concoursUrl,
            @Value("${gateway.url.candidature:http://localhost:8082}") String candidatureUrl,
            @Value("${gateway.url.paiement:http://localhost:8083}") String paiementUrl,
            @Value("${gateway.url.deliberation:http://localhost:8084}") String deliberationUrl,
            @Value("${gateway.url.resultat:http://localhost:8085}") String resultatUrl,
            @Value("${gateway.url.notification:http://localhost:8086}") String notificationUrl,
            @Value("${gateway.url.centre:http://localhost:8087}") String centreUrl,
            @Value("${gateway.url.document:http://localhost:8088}") String documentUrl) {
        return b.routes()
                .route("concours", r -> r
                        .path("/api/concours/**", "/api/etablissements/**", "/api/filieres/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri(concoursUrl))
                // Avant "candidature" : la convocation est sous /api/candidatures
                .route("document", r -> r
                        .path("/api/documents/**", "/api/candidatures/*/pieces/**", "/api/candidatures/*/convocation")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri(documentUrl))
                .route("candidature", r -> r
                        .path("/api/candidats/**", "/api/candidatures/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri(candidatureUrl))
                .route("paiement", r -> r
                        .path("/api/paiements/**", "/api/webhooks/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri(paiementUrl))
                .route("deliberation", r -> r
                        .path("/api/deliberations/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri(deliberationUrl))
                .route("resultat", r -> r
                        .path("/api/resultats/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri(resultatUrl))
                .route("notification", r -> r
                        .path("/api/notifications/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri(notificationUrl))
                .route("centre", r -> r
                        .path("/api/centres/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri(centreUrl))
                .build();
    }
}
