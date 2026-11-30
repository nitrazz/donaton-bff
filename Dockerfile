FROM eclipse-temurin:21-jre

WORKDIR /app

COPY target/bff-0.0.1-SNAPSHOT.jar app.jar

RUN groupadd --system appgroup && useradd --system --gid appgroup appuser

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-Xms128m", "-Xmx512m", "-jar", "app.jar"]
