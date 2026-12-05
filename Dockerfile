# ==========================================
# FinTrack - Production Docker Image
# ==========================================

FROM eclipse-temurin:21-jdk-jammy AS builder

WORKDIR /build

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN sed -i 's/\r$//' mvnw \
    && chmod +x mvnw

RUN ./mvnw -B -ntp dependency:go-offline

COPY src/ src/

RUN ./mvnw -B -ntp -DskipTests package \
    && cp target/expense-tracker-0.0.1-SNAPSHOT.jar /build/fintrack.jar

# ==========================================
# Production Runtime
# ==========================================

FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

RUN groupadd --system fintrack \
    && useradd --system \
       --gid fintrack \
       --home-dir /app \
       --shell /usr/sbin/nologin fintrack

COPY --from=builder \
     --chown=fintrack:fintrack \
     /build/fintrack.jar /app/fintrack.jar

USER fintrack

ENV SPRING_PROFILES_ACTIVE=prod
ENV PORT=8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65.0 -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/fintrack.jar"]
