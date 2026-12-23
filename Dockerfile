# JGame Server Dockerfile
# Authors: Google Gemini (Antigravity), Silvere Martin-Michiellot

FROM maven:3.9-eclipse-temurin-25 AS builder

WORKDIR /app
COPY pom.xml .
COPY jgame-core/pom.xml jgame-core/
COPY jgame-server/pom.xml jgame-server/
COPY jgame-client-java/pom.xml jgame-client-java/
COPY jgame-games/pom.xml jgame-games/
COPY jgame-games/jgame-game-chess/pom.xml jgame-games/jgame-game-chess/
COPY jgame-games/jgame-game-checkers/pom.xml jgame-games/jgame-game-checkers/
COPY jgame-games/jgame-game-goose/pom.xml jgame-games/jgame-game-goose/
COPY jgame-games/jgame-game-solitaire/pom.xml jgame-games/jgame-game-solitaire/

# Copy source and build server + dependencies
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn package dependency:copy-dependencies -DskipTests -pl jgame-server -am -B

# Runtime image
FROM eclipse-temurin:25-jre-alpine

RUN addgroup -S jgame && adduser -S -G jgame -u 10001 jgame

WORKDIR /app

# Copy server JAR and runtime dependencies
COPY --from=builder /app/jgame-server/target/jgame-server-*.jar /app/app.jar
COPY --from=builder /app/jgame-server/target/dependency/*.jar /app/libs/

# Create writable data & plugins directories
RUN mkdir -p /app/data /app/plugins /app/logs && chown -R jgame:jgame /app

USER jgame

EXPOSE 8080

ENV JAVA_OPTS="-Xmx512m"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -cp /app/app.jar:/app/libs/* org.jgame.server.JGameServer"]
