# concours-service : copie le jar déjà construit (mvn package), sans relancer Maven.
# Construction : cd services/concours-service && docker build -t concourscam/concours-service:dev .
FROM eclipse-temurin:21-jre

RUN useradd --system --uid 10001 appuser
WORKDIR /app
COPY target/concours-service-0.1.0-SNAPSHOT.jar app.jar

USER appuser
EXPOSE 8081

# Adresses et mots de passe viennent de l'environnement :
#   SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

ENTRYPOINT ["java", "-jar", "app.jar"]
