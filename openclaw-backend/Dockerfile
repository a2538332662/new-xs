FROM eclipse-temurin:11-jre

WORKDIR /app

ARG JAR_FILE=openclaw-backend.jar

COPY ${JAR_FILE} app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

