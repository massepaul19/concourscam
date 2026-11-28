FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/deliberation-service-0.1.0-SNAPSHOT.jar app.jar
RUN useradd -r app
USER app
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
