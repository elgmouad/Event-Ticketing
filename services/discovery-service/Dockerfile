# Build stage: Maven and the JDK are not part of the final image.
FROM maven:3.9-eclipse-temurin-25-alpine AS build
WORKDIR /workspace

# Dependencies change less often than the code: this layer is reused by later builds.
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
# Tests run in the continuous integration pipeline, before the image is published.
RUN mvn -B -ntp package -DskipTests \
    && cp target/discovery-service-*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --destination extracted

# Runtime stage: a small Java runtime image and an unprivileged user.
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
WORKDIR /app

COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER 10001:10001
EXPOSE 8761
HEALTHCHECK --interval=10s --timeout=5s --start-period=40s --retries=12 \
    CMD ["wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8761/actuator/health"]
ENTRYPOINT ["java", "-jar", "app.jar"]
