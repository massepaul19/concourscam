#!/usr/bin/env bash
# Crée la classe principale, application.yml et la sécurité provisoire de chaque service.
# Ne remplace jamais un fichier existant.
set -euo pipefail
cd "$(dirname "$0")/.."

gen() { # dossier port paquet classe type(servlet|reactive)
  d=services/$1; port=$2; pkg=$3; cls=$4; kind=$5
  j=$d/src/main/java/cm/concourscam/$pkg; r=$d/src/main/resources
  mkdir -p "$j" "$r"
  [ -e "$j/$cls.java" ] || cat > "$j/$cls.java" << JAVA
package cm.concourscam.$pkg;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class $cls {
    public static void main(String[] args) {
        SpringApplication.run($cls.class, args);
    }
}
JAVA
  if [ "$kind" = reactive ]; then
    [ -e "$j/SecurityConfig.java" ] || cat > "$j/SecurityConfig.java" << JAVA
package cm.concourscam.$pkg;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/** Provisoire : tout est ouvert. Sera remplacé par la validation du jeton Keycloak. */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {
    @Bean
    SecurityWebFilterChain chain(ServerHttpSecurity http) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(e -> e.anyExchange().permitAll())
                .build();
    }
}
JAVA
  else
    [ -e "$j/SecurityConfig.java" ] || cat > "$j/SecurityConfig.java" << JAVA
package cm.concourscam.$pkg;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/** Provisoire : tout est ouvert. Sera remplacé par la validation du jeton Keycloak. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .build();
    }
}
JAVA
  fi
  [ -e "$r/application.yml" ] || cat > "$r/application.yml" << YML
server:
  port: $port

spring:
  application:
    name: $1
  # Squelette : bases et files désactivées. Retirer une ligne quand le service s'y connecte.
  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration
      - org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration
      - org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration
      - org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration
      - org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration
      - org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration
      - org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration
      - org.springframework.boot.autoconfigure.data.redis.RedisReactiveAutoConfiguration
      - org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration
      - org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration
      - org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration
      - org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration

management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      probes:
        enabled: true
YML
  echo "  ok : $1 (port $port)"
}

gen gateway              8090 gateway      GatewayApplication      reactive
gen concours-service     8081 concours     ConcoursApplication     servlet
gen candidature-service  8082 candidature  CandidatureApplication  servlet
gen paiement-service     8083 paiement     PaiementApplication     servlet
gen deliberation-service 8084 deliberation DeliberationApplication servlet
gen resultat-service     8085 resultat     ResultatApplication     servlet
gen notification-service 8086 notification NotificationApplication servlet
