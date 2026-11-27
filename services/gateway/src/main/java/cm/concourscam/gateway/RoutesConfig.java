package cm.concourscam.gateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RoutesConfig {
    @Bean
    RouteLocator routes(RouteLocatorBuilder b) {
        return b.routes()
                .route("concours", r -> r
                        .path("/api/concours/**", "/api/etablissements/**", "/api/filieres/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri("http://localhost:8081"))
                .route("candidature", r -> r
                        .path("/api/candidats/**", "/api/candidatures/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri("http://localhost:8082"))
                .route("paiement", r -> r
                        .path("/api/paiements/**", "/api/webhooks/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri("http://localhost:8083"))
                .route("deliberation", r -> r
                        .path("/api/deliberations/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri("http://localhost:8084"))
                .route("resultat", r -> r
                        .path("/api/resultats/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri("http://localhost:8085"))
                .route("notification", r -> r
                        .path("/api/notifications/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri("http://localhost:8086"))
                .route("centre", r -> r
                        .path("/api/centres/**")
                        .filters(f -> f.addResponseHeader("X-Via", "gateway"))
                        .uri("http://localhost:8087"))
                .build();
    }
}
