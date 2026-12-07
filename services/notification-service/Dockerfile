# notification-service : copie le jar déjà construit (mvn package), sans relancer Maven.
# Construction : cd services/notification-service && docker build -t concourscam/notification-service:dev .
FROM eclipse-temurin:21-jre

RUN useradd --system --uid 10001 appuser
WORKDIR /app
COPY target/notification-service-0.1.0-SNAPSHOT.jar app.jar

USER appuser
EXPOSE 8086

# Adresses et mots de passe viennent de l'environnement (voir docker-compose.yml) :
#   SPRING_DATA_MONGODB_URI
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

ENTRYPOINT ["java", "-jar", "app.jar"]
