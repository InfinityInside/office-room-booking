# syntax=docker/dockerfile:1

# ---- Build stage: compile and package with the full JDK ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# 1. Maven wrapper and pom first, so dependencies are cached until the pom changes.
COPY backend-spring/.mvn backend-spring/.mvn
COPY backend-spring/mvnw backend-spring/pom.xml backend-spring/
RUN chmod +x backend-spring/mvnw && cd backend-spring && ./mvnw -B -q dependency:go-offline

# 2. The contract the code is generated from, then the sources.
COPY api-contract/dist/openapi.yaml api-contract/dist/openapi.yaml
COPY backend-spring/src backend-spring/src
RUN cd backend-spring && ./mvnw -B -q package -DskipTests

# 3. Split the fat jar into layers, from least to most often changed.
RUN java -Djarmode=tools -jar backend-spring/target/*.jar extract --layers --launcher --destination extracted

# ---- Runtime stage: only a JRE and the app ----
FROM eclipse-temurin:25-jre
RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app

COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]