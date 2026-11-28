# gateway : copie le jar déjà construit (mvn package), sans relancer Maven.
# Construction : cd services/gateway && docker build -t concourscam/gateway:dev .
FROM eclipse-temurin:21-jre

RUN useradd --system --uid 10001 appuser
WORKDIR /app
COPY target/*.jar app.jar

USER appuser
EXPOSE 8090

# Adresses des services : GATEWAY_URL_CONCOURS, GATEWAY_URL_CANDIDATURE, etc.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

ENTRYPOINT ["java", "-jar", "app.jar"]
