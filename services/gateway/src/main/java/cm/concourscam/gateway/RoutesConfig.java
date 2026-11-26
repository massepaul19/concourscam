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
                .build();
    }
}
