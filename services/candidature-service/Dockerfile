# candidature-service : copie le jar déjà construit (mvn package), sans relancer Maven.
# Construction : cd services/candidature-service && docker build -t concourscam/candidature-service:dev .
FROM eclipse-temurin:21-jre

RUN useradd --system --uid 10001 appuser
WORKDIR /app
COPY target/candidature-service-0.1.0-SNAPSHOT.jar app.jar

USER appuser
EXPOSE 8082

# Adresses et mots de passe viennent de l'environnement (voir docker-compose.yml) :
#   SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD
#   CANDIDATURE_CONCOURSSERVICEURL
#   CANDIDATURE_MINIO_ENDPOINT, CANDIDATURE_MINIO_ACCESSKEY, CANDIDATURE_MINIO_SECRETKEY
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

ENTRYPOINT ["java", "-jar", "app.jar"]
