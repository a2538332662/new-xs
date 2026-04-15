FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY clashcube-common/pom.xml clashcube-common/pom.xml
COPY clashcube-domain/pom.xml clashcube-domain/pom.xml
COPY clashcube-infra/pom.xml clashcube-infra/pom.xml
COPY clashcube-app/pom.xml clashcube-app/pom.xml
COPY clashcube-api/pom.xml clashcube-api/pom.xml

RUN mvn -q -pl clashcube-api -am -DskipTests package || true

COPY . .
RUN mvn -q -pl clashcube-api -am -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/clashcube-api/target/clashcube-api-*.jar /app/app.jar
EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
