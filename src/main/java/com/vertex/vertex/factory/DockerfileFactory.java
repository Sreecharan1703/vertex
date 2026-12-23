package com.vertex.vertex.factory;

public final class DockerfileFactory {

    private DockerfileFactory() {}

    public static String forStack(String techStack) {
        if (techStack == null) {
            throw new IllegalArgumentException("techStack is required");
        }

        return switch (techStack.trim().toUpperCase()) {
            case "SPRING_BOOT_MAVEN" -> """
                FROM maven:3.9-eclipse-temurin-21 AS build
                WORKDIR /app
                COPY pom.xml .
                RUN mvn -B -q -DskipTests dependency:go-offline || true
                COPY src ./src
                RUN mvn -B -q -DskipTests clean package
                RUN cp "$(ls target/*.jar | grep -v -- '-plain.jar' | head -n 1)" /app/app.jar

                FROM eclipse-temurin:21-jre
                WORKDIR /app
                COPY --from=build /app/app.jar app.jar
                EXPOSE 8080
                ENTRYPOINT ["java", "-jar", "app.jar"]
                """;

            case "SPRING_BOOT_GRADLE" -> """
                FROM gradle:8-jdk21 AS build
                WORKDIR /app
                COPY build.gradle* settings.gradle* ./
                COPY src ./src
                RUN gradle --no-daemon -q clean bootJar -x test
                RUN cp "$(ls build/libs/*.jar | grep -v -- '-plain.jar' | head -n 1)" /app/app.jar

                FROM eclipse-temurin:21-jre
                WORKDIR /app
                COPY --from=build /app/app.jar app.jar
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
                CMD ["sh", "-c", "if [ -f server.js ]; then node server.js; elif [ -f index.js ]; then node index.js; else npm start; fi"]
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
