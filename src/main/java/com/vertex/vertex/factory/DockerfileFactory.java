package com.vertex.vertex.factory;

public final class DockerfileFactory {

    private DockerfileFactory() {}

    public static String forStack(String techStack) {
        if (techStack == null) {
            throw new IllegalArgumentException("techStack is required");
        }

        return switch (techStack.trim().toUpperCase()) {
            case "SPRING_BOOT_MAVEN" -> """
                FROM eclipse-temurin:21-jdk AS build
                WORKDIR /app
                COPY pom.xml .
                COPY mvnw* .
                COPY .mvn .mvn
                RUN chmod +x mvnw 2>/dev/null || true
                RUN if [ -f ./mvnw ]; then ./mvnw -q -DskipTests dependency:go-offline; else mvn -q -DskipTests dependency:go-offline; fi
                COPY src ./src
                RUN if [ -f ./mvnw ]; then ./mvnw -q -DskipTests package; else mvn -q -DskipTests package; fi

                FROM eclipse-temurin:21-jre
                WORKDIR /app
                COPY --from=build /app/target/*.jar app.jar
                EXPOSE 8080
                ENTRYPOINT ["java", "-jar", "app.jar"]
                """;

            case "SPRING_BOOT_GRADLE" -> """
                FROM eclipse-temurin:21-jdk AS build
                WORKDIR /app
                COPY build.gradle* settings.gradle* gradle* ./
                COPY gradle ./gradle
                RUN chmod +x gradlew 2>/dev/null || true
                RUN if [ -f ./gradlew ]; then ./gradlew -q bootJar -x test --offline || ./gradlew -q bootJar -x test; fi
                COPY src ./src
                RUN ./gradlew -q bootJar -x test

                FROM eclipse-temurin:21-jre
                WORKDIR /app
                COPY --from=build /app/build/libs/*.jar app.jar
                EXPOSE 8080
                ENTRYPOINT ["java", "-jar", "app.jar"]
                """;

            case "NODE_EXPRESS" -> """
                FROM node:20-alpine
                WORKDIR /app
                COPY package*.json ./
                RUN npm ci --omit=dev || npm install --omit=dev
                COPY . .
                EXPOSE 3000
                CMD ["node", "server.js"]
                """;

            case "PYTHON_FASTAPI" -> """
                FROM python:3.12-slim
                WORKDIR /app
                COPY requirements.txt .
                RUN pip install --no-cache-dir -r requirements.txt
                COPY . .
                EXPOSE 8000
                CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]
                """;

            case "PYTHON_FLASK" -> """
                FROM python:3.12-slim
                WORKDIR /app
                COPY requirements.txt .
                RUN pip install --no-cache-dir -r requirements.txt
                COPY . .
                EXPOSE 5000
                ENV FLASK_APP=app.py
                CMD ["flask", "run", "--host=0.0.0.0", "--port=5000"]
                """;

            case "PYTHON_DJANGO" -> """
                FROM python:3.12-slim
                WORKDIR /app
                COPY requirements.txt .
                RUN pip install --no-cache-dir -r requirements.txt
                COPY . .
                EXPOSE 8000
                CMD ["python", "manage.py", "runserver", "0.0.0.0:8000"]
                """;

            case "STATIC_VITE_REACT" -> """
                FROM node:20-alpine AS build
                WORKDIR /app
                COPY package*.json ./
                RUN npm ci || npm install
                COPY . .
                RUN npm run build

                FROM nginx:alpine
                COPY --from=build /app/dist /usr/share/nginx/html
                EXPOSE 80
                """;

            default -> throw new IllegalArgumentException("Unsupported techStack: " + techStack);
        };
    }
}
