FROM eclipse-temurin:17-jdk-alpine
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar

# Production: publish as -p 8089:8089. Override Amazon SP-API secrets via env at runtime.
ENV SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=8089 \
    PORT=8089

EXPOSE 8089
ENTRYPOINT ["java","-jar","/app.jar"]
