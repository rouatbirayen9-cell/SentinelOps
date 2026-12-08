FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

RUN groupadd --system sentinelops && \
    useradd --system --gid sentinelops sentinelops

COPY target/*.jar app.jar

USER sentinelops

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]