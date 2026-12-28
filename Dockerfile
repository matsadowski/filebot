FROM maven:3.9-eclipse-temurin-21 AS builder
ARG MAVEN_MIRROR_URL=""
WORKDIR /build
RUN if [ -n "$MAVEN_MIRROR_URL" ]; then \
      mkdir -p /root/.m2 && \
      printf '<settings><mirrors><mirror><id>custom-central-mirror</id><url>%s</url><mirrorOf>central</mirrorOf></mirror></mirrors></settings>' "$MAVEN_MIRROR_URL" > /root/.m2/settings.xml; \
    fi
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && mkdir -p /app/filebot-workspace /app/rules /app/logs
COPY --from=builder /build/target/filebot-*.jar /app/app.jar
COPY test.json /app/rules/test.json
ENV FILEBOT_WORKSPACE_DIR=/app/filebot-workspace
ENV FILEBOT_RULES_DIR=/app/rules
ENV LOG_FILE=/app/logs/filebot.log
ENV SERVER_PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
