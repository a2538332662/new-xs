# ClashCube Backend (Java + MySQL + Maven)

## Requirements
- Java 21 (or 17)
- Maven 3.9+ (recommended)

## Run (dev)
From `clashcube-backend/`:

```bash
mvn -q -pl clashcube-api -am test
mvn -q -pl clashcube-api spring-boot:run
```

Then open:
- `http://localhost:8080/api/health`
- `http://localhost:8080/swagger-ui`

## Run with MySQL

```bash
export SPRING_DATASOURCE_URL="jdbc:mysql://127.0.0.1:3306/clashcube?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
export SPRING_DATASOURCE_USERNAME="root"
export SPRING_DATASOURCE_PASSWORD="root"

mvn -q -pl clashcube-api -am test
mvn -q -pl clashcube-api spring-boot:run -Dspring-boot.run.profiles=mysql
```

## Install Maven (macOS)

```bash
brew install maven
```

